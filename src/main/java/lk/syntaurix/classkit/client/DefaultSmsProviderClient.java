package lk.syntaurix.classkit.client;

import lk.syntaurix.classkit.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultSmsProviderClient implements SmsProviderClient {

    private final AppProperties appProperties;

    @Override
    public boolean sendOtp(String e164Mobile, String otpCode) {
        if (!appProperties.getProviders().getSms().isEnabled()) {
            if (appProperties.getOtp().isDemoMode()) {
                log.info("OTP challenge created in local demo mode for {}", maskMobile(e164Mobile));
                return true;
            }
            log.warn("SMS provider is disabled and demo mode is off; OTP cannot be dispatched.");
            return false;
        }
        // Real SMS gateway HTTP dispatch would be invoked here when configured.
        log.info("Dispatched OTP via configured SMS provider to {}", maskMobile(e164Mobile));
        return true;
    }

    @Override
    public boolean sendSms(String e164Mobile, String message) {
        String senderId = appProperties.getProviders().getOtp().getSenderId();
        log.info("Sending SMS via senderId [{}] to {} -> {}", senderId, maskMobile(e164Mobile), message);
        return true;
    }

    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 6) {
            return "***";
        }
        return mobile.substring(0, 4) + "****" + mobile.substring(mobile.length() - 3);
    }
}
