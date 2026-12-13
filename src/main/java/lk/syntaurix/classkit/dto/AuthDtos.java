package lk.syntaurix.classkit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

public final class AuthDtos {

    private AuthDtos() {
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class OtpSendRequest {
        @NotBlank(message = "Mobile number is required.")
        private String mobileNumber;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class OtpResendRequest {
        @NotBlank(message = "Challenge ID is required.")
        private String challengeId;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class OtpVerifyRequest {
        @NotBlank(message = "Challenge ID is required.")
        private String challengeId;
        @NotBlank(message = "OTP code is required.")
        @Size(min = 4, max = 10)
        private String otpCode;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CustomerRegisterRequest {
        @NotBlank(message = "Continuation token is required.")
        private String continuationToken;
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 120)
        private String fullName;
        private String email;
        private String password;
        private String preferredLanguage;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class MobileLoginRequest {
        @NotBlank(message = "Mobile number is required.")
        private String mobileNumber;
        @NotBlank(message = "Password is required.")
        private String password;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class MobileResetPasswordRequest {
        @NotBlank(message = "Challenge ID is required.")
        private String challengeId;
        @NotBlank(message = "OTP code is required.")
        private String otpCode;
        @NotBlank(message = "New password is required.")
        @Size(min = 6, max = 100)
        private String newPassword;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RefreshRequest {
        @NotBlank(message = "Refresh token is required.")
        private String refreshToken;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class StaffLoginRequest {
        @NotBlank(message = "Username is required.")
        private String username;
        @NotBlank(message = "Password is required.")
        private String password;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class OtpSendResponse {
        private String challengeId;
        private String maskedMobile;
        private long expiresInSeconds;
        private long resendAfterSeconds;
        private boolean demoMode;
        private String demoOtpHint;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class OtpVerifyResponse {
        private boolean registrationRequired;
        private String continuationToken;
        private AuthTokensResponse tokens;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AuthTokensResponse {
        private String accessToken;
        private String refreshToken;
        private long expiresInSeconds;
        private String principalType;
        private CustomerProfileDto customer;
        private StaffProfileDto staff;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CustomerProfileDto {
        private Long id;
        private String mobileNumber;
        private String fullName;
        private String email;
        private String preferredLanguage;
        private boolean active;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class EmailRegisterRequest {
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 120)
        private String fullName;
        @NotBlank(message = "Email address is required.")
        private String email;
        @NotBlank(message = "Password is required.")
        @Size(min = 6, max = 100)
        private String password;
        private String mobileNumber;
        private String preferredLanguage;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class EmailLoginRequest {
        @NotBlank(message = "Email address is required.")
        private String email;
        @NotBlank(message = "Password is required.")
        private String password;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class EmailVerifyRequest {
        @NotBlank(message = "Email address is required.")
        private String email;
        @NotBlank(message = "Verification code is required.")
        private String code;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ForgotPasswordRequest {
        @NotBlank(message = "Email address is required.")
        private String email;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ResetPasswordRequest {
        @NotBlank(message = "Email address is required.")
        private String email;
        @NotBlank(message = "Reset code is required.")
        private String code;
        @NotBlank(message = "New password is required.")
        @Size(min = 6, max = 100)
        private String newPassword;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ChangePasswordRequest {
        private String currentPassword;
        @NotBlank(message = "New password is required.")
        @Size(min = 6, max = 100)
        private String newPassword;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class EmailAuthActionResponse {
        private String email;
        private boolean verificationRequired;
        private String demoCodeHint;
        private AuthTokensResponse tokens;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StaffProfileDto {
        private Long id;
        private String username;
        private String fullName;
        private Set<String> roles;
        private boolean active;
    }
}
