package lk.syntaurix.classkit.client;

import lk.syntaurix.classkit.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class SmsLenzClient {

    private final AppProperties appProperties;
    private final RestClient restClient;

    public SmsLenzClient(AppProperties appProperties) {
        this.appProperties = appProperties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeout = appProperties.getProviders().getSmslenz().getTimeoutMs();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public void sendSms(String e164Mobile, String message) {
        var cfg = appProperties.getProviders().getSmslenz();
        if (!cfg.isEnabled()) {
            log.debug("SMSLenz disabled; skipping SMS dispatch.");
            return;
        }
        if (cfg.getUserId() == null || cfg.getApiKey() == null) {
            log.warn("SMSLenz enabled but credentials are missing.");
            return;
        }
        try {
            restClient.post()
                    .uri(cfg.getBaseUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "user_id", cfg.getUserId(),
                            "api_key", cfg.getApiKey(),
                            "sender_id", cfg.getSenderId(),
                            "contacts", List.of(e164Mobile),
                            "message", message
                    ))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Order bill SMS dispatched via SMSLenz to {}", maskMobile(e164Mobile));
        } catch (Exception ex) {
            // Never block order placement if SMS gateway fails
            log.warn("SMSLenz dispatch failed for {}: {}", maskMobile(e164Mobile), ex.getMessage());
        }
    }

    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 6) return "***";
        return mobile.substring(0, 4) + "****" + mobile.substring(mobile.length() - 3);
    }
}
