package lk.syntaurix.classkit.client;

public interface SmsProviderClient {
    boolean sendOtp(String e164Mobile, String otpCode);
    boolean sendSms(String e164Mobile, String message);
}
