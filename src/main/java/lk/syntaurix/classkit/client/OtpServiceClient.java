package lk.syntaurix.classkit.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.config.AppProperties;
import lk.syntaurix.classkit.exceptions.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class OtpServiceClient {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public OtpServiceClient(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeout = appProperties.getProviders().getOtp().getTimeoutMs();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public OtpGatewaySendResult send(String e164Mobile) {
        var cfg = appProperties.getProviders().getOtp();
        String url = cfg.getBaseUrl().replaceAll("/+$", "") + "/send";
        try {
            String raw = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("SMS-Sender-ID", cfg.getSenderId())
                    .header("X-Request-ID", UUID.randomUUID().toString())
                    .body(Map.of(
                            "mobileNumber", e164Mobile,
                            "purpose", cfg.getPurpose()
                    ))
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            JsonNode payload = root.path("payload");
            return new OtpGatewaySendResult(
                    payload.path("requestId").asText(),
                    payload.path("maskedRecipient").asText(),
                    payload.path("expiresInSeconds").asLong(120),
                    payload.path("resendAvailableInSeconds").asLong(30)
            );
        } catch (RestClientResponseException ex) {
            throw mapUpstreamError(ex);
        } catch (Exception ex) {
            log.error("OTP send call failed: {}", ex.getMessage());
            throw ApiException.serviceUnavailable("OTP_SERVICE_UNAVAILABLE",
                    "Verification service is currently unavailable. Please try again shortly.");
        }
    }

    public OtpGatewaySendResult resend(String providerRequestId) {
        var cfg = appProperties.getProviders().getOtp();
        String url = cfg.getBaseUrl().replaceAll("/+$", "") + "/resend";
        try {
            String raw = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("SMS-Sender-ID", cfg.getSenderId())
                    .header("X-Request-ID", UUID.randomUUID().toString())
                    .body(Map.of("requestId", providerRequestId))
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            JsonNode payload = root.path("payload");
            return new OtpGatewaySendResult(
                    payload.path("requestId").asText(),
                    payload.path("maskedRecipient").asText(),
                    payload.path("expiresInSeconds").asLong(120),
                    payload.path("resendAvailableInSeconds").asLong(30)
            );
        } catch (RestClientResponseException ex) {
            throw mapUpstreamError(ex);
        } catch (Exception ex) {
            log.error("OTP resend call failed: {}", ex.getMessage());
            throw ApiException.serviceUnavailable("OTP_SERVICE_UNAVAILABLE",
                    "Verification service is currently unavailable. Please try again shortly.");
        }
    }

    public boolean validate(String providerRequestId, String otp) {
        var cfg = appProperties.getProviders().getOtp();
        String url = cfg.getBaseUrl().replaceAll("/+$", "") + "/validate";
        try {
            String raw = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Request-ID", UUID.randomUUID().toString())
                    .body(Map.of(
                            "requestId", providerRequestId,
                            "otp", otp.trim()
                    ))
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            return root.path("payload").path("verified").asBoolean(false);
        } catch (RestClientResponseException ex) {
            throw mapUpstreamError(ex);
        } catch (Exception ex) {
            log.error("OTP validate call failed: {}", ex.getMessage());
            throw ApiException.serviceUnavailable("OTP_SERVICE_UNAVAILABLE",
                    "Verification service is currently unavailable. Please try again shortly.");
        }
    }

    private ApiException mapUpstreamError(RestClientResponseException ex) {
        String code = "OTP_VERIFICATION_FAILED";
        String message = "Verification could not be completed. Please try again.";
        try {
            JsonNode root = objectMapper.readTree(ex.getResponseBodyAsString());
            if (root.hasNonNull("statusDescription")) {
                message = root.get("statusDescription").asText();
            }
            JsonNode errs = root.path("errors");
            if (errs.isArray() && !errs.isEmpty()) {
                JsonNode first = errs.get(0);
                if (first.hasNonNull("code")) code = first.get("code").asText();
                if (first.hasNonNull("message")) message = first.get("message").asText();
            }
        } catch (Exception ignored) {
        }
        int status = ex.getStatusCode().value();
        HttpStatus mapped = switch (status) {
            case 400 -> HttpStatus.BAD_REQUEST;
            case 404 -> HttpStatus.NOT_FOUND;
            case 409 -> HttpStatus.CONFLICT;
            case 429 -> HttpStatus.TOO_MANY_REQUESTS;
            default -> HttpStatus.BAD_GATEWAY;
        };
        return new ApiException(mapped, code, message);
    }

    public record OtpGatewaySendResult(
            String requestId,
            String maskedRecipient,
            long expiresInSeconds,
            long resendAvailableInSeconds
    ) {
    }
}
