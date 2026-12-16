package lk.syntaurix.classkit.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    private static final Pattern SAFE_CID = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");
    private static final Pattern SENSITIVE_JSON_FIELD = Pattern.compile(
            "\"(otp|code|password|token|accessToken|refreshToken|apiKey|secret)\"\\s*:\\s*\"[^\"]*\"",
            Pattern.CASE_INSENSITIVE
    );

    private final AppProperties appProperties;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String incoming = request.getHeader(HEADER_NAME);
        String cid = (incoming != null && SAFE_CID.matcher(incoming.trim()).matches())
                ? incoming.trim()
                : UUID.randomUUID().toString();

        MDC.put(MDC_KEY, cid);
        response.setHeader(HEADER_NAME, cid);

        String path = request.getServletPath();
        boolean isDiagnosticCandidate = appProperties.getDiagnostics().isCurlLoggingEnabled()
                && !isExcludedPath(path)
                && !isBinaryOrMultipart(request.getContentType());

        long startNs = System.nanoTime();
        HttpServletRequest reqToUse = isDiagnosticCandidate
                ? new ContentCachingRequestWrapper(request, 8192)
                : request;
        HttpServletResponse resToUse = isDiagnosticCandidate
                ? new ContentCachingResponseWrapper(response)
                : response;

        log.info("Inbound {} {}", request.getMethod(), path);

        try {
            filterChain.doFilter(reqToUse, resToUse);
        } finally {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            log.info("Completed {} {} -> {} ({} ms)", request.getMethod(), path, resToUse.getStatus(), durationMs);

            if (isDiagnosticCandidate
                    && reqToUse instanceof ContentCachingRequestWrapper wrappedReq
                    && resToUse instanceof ContentCachingResponseWrapper wrappedRes) {
                logSanitisedDiagnostics(wrappedReq, wrappedRes);
                wrappedRes.copyBodyToResponse();
            }
            MDC.remove(MDC_KEY);
        }
    }

    private boolean isExcludedPath(String path) {
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs");
    }

    private boolean isBinaryOrMultipart(String contentType) {
        if (contentType == null) {
            return false;
        }
        String lower = contentType.toLowerCase();
        return lower.contains(MediaType.MULTIPART_FORM_DATA_VALUE)
                || lower.contains(MediaType.APPLICATION_OCTET_STREAM_VALUE)
                || lower.startsWith("image/")
                || lower.startsWith("video/");
    }

    private void logSanitisedDiagnostics(ContentCachingRequestWrapper req, ContentCachingResponseWrapper res) {
        String reqBody = new String(req.getContentAsByteArray(), StandardCharsets.UTF_8);
        String resBody = new String(res.getContentAsByteArray(), StandardCharsets.UTF_8);
        String maskedReq = maskSensitive(truncate(reqBody, 1024));
        String maskedRes = maskSensitive(truncate(resBody, 1024));
        log.debug("Diag {} {} reqBody={} resStatus={} resBody={}",
                req.getMethod(), req.getServletPath(), maskedReq, res.getStatus(), maskedRes);
    }

    private String maskSensitive(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        return SENSITIVE_JSON_FIELD.matcher(raw).replaceAll("\"$1\":\"***\"");
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...(truncated)";
    }
}
