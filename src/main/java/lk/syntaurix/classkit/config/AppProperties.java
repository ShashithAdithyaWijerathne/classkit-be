package lk.syntaurix.classkit.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    @Valid
    private Time time = new Time();
    @Valid
    private Security security = new Security();
    @Valid
    private Otp otp = new Otp();
    @Valid
    private Admin admin = new Admin();
    private Seed seed = new Seed();
    @Valid
    private Storage storage = new Storage();
    @Valid
    private Upload upload = new Upload();
    private Diagnostics diagnostics = new Diagnostics();
    private Providers providers = new Providers();

    @Getter
    @Setter
    public static class Time {
        @NotBlank
        private String timezone = "Asia/Colombo";
        @NotBlank
        private String timestampFormat = "yyyy-MM-dd HH:mm:ss";
    }

    @Getter
    @Setter
    public static class Security {
        @NotBlank
        private String jwtSecret;
        @Min(1)
        private long accessTokenTtlMinutes = 15;
        @Min(1)
        private long refreshTokenTtlDays = 14;
        private List<String> corsAllowedOrigins = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Otp {
        private boolean demoMode = false;
        private String demoCode = "123456";
        @Min(30)
        private long ttlSeconds = 300;
        @Min(10)
        private long resendCooldownSeconds = 45;
        @Min(1)
        private int maxAttempts = 5;
        @Min(60)
        private long rateLimitWindowSeconds = 900;
        @Min(1)
        private int rateLimitMaxRequests = 5;
    }

    @Getter
    @Setter
    public static class Admin {
        private boolean bootstrapEnabled = false;
        private String bootstrapUsername;
        private String bootstrapPassword;
        private String bootstrapFullName = "ClassKit Store Owner";
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean demoData = false;
    }

    @Getter
    @Setter
    public static class Storage {
        @NotBlank
        private String uploadDir = "./storage/uploads";
    }

    @Getter
    @Setter
    public static class Upload {
        private String provider = "local";
        private String dir = "uploads/images";
        private String baseUrl = "";
        private long maxBytes = 5242880L;
        private boolean malwareScanEnabled = false;
        private Cloudinary cloudinary = new Cloudinary();

        @Getter
        @Setter
        public static class Cloudinary {
            private String cloudName;
            private String apiKey;
            private String apiSecret;
            private String folder = "classKit";
        }
    }

    @Getter
    @Setter
    public static class Diagnostics {
        private boolean curlLoggingEnabled = false;
    }

    @Getter
    @Setter
    public static class Providers {
        private OtpProvider otp = new OtpProvider();
        private SmsLenz smslenz = new SmsLenz();
        private Sms sms = new Sms();
        private Payment payment = new Payment();
        private Courier courier = new Courier();

        @Getter
        @Setter
        public static class OtpProvider {
            private boolean enabled = false;
            private String baseUrl = "http://201.18.211.102:5009/otp-service/api/v1/otp";
            private String senderId = "SYNTAURIX";
            private String purpose = "LOGIN";
            private int timeoutMs = 8000;
        }

        @Getter
        @Setter
        public static class SmsLenz {
            private boolean enabled = false;
            private String baseUrl = "https://smslenz.lk/api/send-bulk-sms";
            private String userId;
            private String apiKey;
            private String senderId = "SYNTAURIX";
            private int timeoutMs = 8000;
        }

        @Getter
        @Setter
        public static class Sms {
            private boolean enabled = false;
            private String baseUrl;
            private String apiKey;
        }

        @Getter
        @Setter
        public static class Payment {
            private boolean onlineEnabled = false;
            private boolean codEnabled = true;
        }

        @Getter
        @Setter
        public static class Courier {
            private boolean webhookEnabled = false;
            private String webhookSecret;
        }
    }
}
