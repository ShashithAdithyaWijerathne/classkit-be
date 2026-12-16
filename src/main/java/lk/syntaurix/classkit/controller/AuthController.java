package lk.syntaurix.classkit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.security.AuthenticatedPrincipal;
import lk.syntaurix.classkit.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Customer OTP authentication and staff sign-in")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/auth/otp/send")
    @Operation(summary = "Send OTP to Sri Lankan mobile number")
    public StandardResponse<AuthDtos.OtpSendResponse> sendOtp(@Valid @RequestBody AuthDtos.OtpSendRequest request) {
        return StandardResponse.ok("Verification code sent.", authService.sendOtp(request));
    }

    @PostMapping("/auth/otp/resend")
    @Operation(summary = "Resend OTP for an active challenge")
    public StandardResponse<AuthDtos.OtpSendResponse> resendOtp(@Valid @RequestBody AuthDtos.OtpResendRequest request) {
        return StandardResponse.ok("Verification code resent.", authService.resendOtp(request));
    }

    @PostMapping("/auth/otp/verify")
    @Operation(summary = "Verify OTP and issue tokens or registration continuation")
    public StandardResponse<AuthDtos.OtpVerifyResponse> verifyOtp(@Valid @RequestBody AuthDtos.OtpVerifyRequest request) {
        return StandardResponse.ok("Verification processed.", authService.verifyOtp(request));
    }

    @PostMapping("/auth/register")
    @Operation(summary = "Complete first-time customer registration")
    public StandardResponse<AuthDtos.AuthTokensResponse> register(@Valid @RequestBody AuthDtos.CustomerRegisterRequest request) {
        return StandardResponse.ok("Account created successfully.", authService.registerCustomer(request));
    }

    @PostMapping("/auth/mobile/login")
    @Operation(summary = "Sign in with Sri Lankan mobile number and password")
    public StandardResponse<AuthDtos.AuthTokensResponse> loginMobile(@Valid @RequestBody AuthDtos.MobileLoginRequest request) {
        return StandardResponse.ok("Signed in successfully.", authService.loginWithMobile(request));
    }

    @PostMapping("/auth/mobile/password/forgot")
    @Operation(summary = "Send OTP to mobile number for password reset")
    public StandardResponse<AuthDtos.OtpSendResponse> forgotPasswordMobile(@Valid @RequestBody AuthDtos.OtpSendRequest request) {
        return StandardResponse.ok("Verification code sent to your mobile.", authService.forgotPasswordMobile(request));
    }

    @PostMapping("/auth/mobile/password/reset")
    @Operation(summary = "Verify mobile OTP and set new password")
    public StandardResponse<Void> resetPasswordMobile(@Valid @RequestBody AuthDtos.MobileResetPasswordRequest request) {
        authService.resetPasswordMobile(request);
        return StandardResponse.ok("Password updated and sent via SMS.", null);
    }

    @PostMapping("/auth/refresh")
    @Operation(summary = "Refresh customer access token")
    public StandardResponse<AuthDtos.AuthTokensResponse> refreshCustomer(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        return StandardResponse.ok("Session refreshed.", authService.refreshCustomer(request));
    }

    @PostMapping("/auth/logout")
    @Operation(summary = "Revoke customer refresh token")
    public StandardResponse<Void> logoutCustomer(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        authService.logoutCustomer(request);
        return StandardResponse.ok("Signed out successfully.", null);
    }

    @PostMapping("/auth/email/register")
    @Operation(summary = "Register a new customer with email and password")
    public StandardResponse<AuthDtos.EmailAuthActionResponse> registerEmail(@Valid @RequestBody AuthDtos.EmailRegisterRequest request) {
        return StandardResponse.ok("Account created. Please verify your email.", authService.registerWithEmail(request));
    }

    @PostMapping("/auth/email/login")
    @Operation(summary = "Sign in with email and password")
    public StandardResponse<AuthDtos.AuthTokensResponse> loginEmail(@Valid @RequestBody AuthDtos.EmailLoginRequest request) {
        return StandardResponse.ok("Signed in successfully.", authService.loginWithEmail(request));
    }

    @PostMapping("/auth/email/verify")
    @Operation(summary = "Verify customer email address")
    public StandardResponse<AuthDtos.AuthTokensResponse> verifyEmail(@Valid @RequestBody AuthDtos.EmailVerifyRequest request) {
        return StandardResponse.ok("Email verified.", authService.verifyEmail(request));
    }

    @PostMapping("/auth/email/resend")
    @Operation(summary = "Resend email verification code")
    public StandardResponse<AuthDtos.EmailAuthActionResponse> resendEmail(@Valid @RequestBody AuthDtos.ForgotPasswordRequest request) {
        return StandardResponse.ok("Verification code sent.", authService.resendEmailVerification(request));
    }

    @PostMapping("/auth/password/forgot")
    @Operation(summary = "Request password reset code")
    public StandardResponse<AuthDtos.EmailAuthActionResponse> forgotPassword(@Valid @RequestBody AuthDtos.ForgotPasswordRequest request) {
        return StandardResponse.ok("If an account exists, a reset code has been sent.", authService.forgotPassword(request));
    }

    @PostMapping("/auth/password/reset")
    @Operation(summary = "Reset password with verification code")
    public StandardResponse<Void> resetPassword(@Valid @RequestBody AuthDtos.ResetPasswordRequest request) {
        authService.resetPassword(request);
        return StandardResponse.ok("Password updated successfully.", null);
    }

    @PostMapping("/me/password")
    @Operation(summary = "Change customer password", security = @SecurityRequirement(name = "bearerAuth"))
    public StandardResponse<Void> changePassword(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody AuthDtos.ChangePasswordRequest request) {
        authService.changeCustomerPassword(principal.id(), request);
        return StandardResponse.ok("Password updated.", null);
    }

    @PostMapping("/admin/auth/login")
    @Operation(summary = "Staff sign-in")
    public StandardResponse<AuthDtos.AuthTokensResponse> loginStaff(@Valid @RequestBody AuthDtos.StaffLoginRequest request) {
        return StandardResponse.ok("Staff signed in successfully.", authService.loginStaff(request));
    }

    @PostMapping("/admin/auth/refresh")
    @Operation(summary = "Refresh staff access token")
    public StandardResponse<AuthDtos.AuthTokensResponse> refreshStaff(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        return StandardResponse.ok("Staff session refreshed.", authService.refreshStaff(request));
    }

    @PostMapping("/admin/auth/logout")
    @Operation(summary = "Revoke staff refresh token")
    public StandardResponse<Void> logoutStaff(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        authService.logoutStaff(request);
        return StandardResponse.ok("Staff signed out successfully.", null);
    }

    @GetMapping("/admin/auth/me")
    @Operation(summary = "Get current staff profile", security = @SecurityRequirement(name = "bearerAuth"))
    public StandardResponse<AuthDtos.StaffProfileDto> currentStaff(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return StandardResponse.ok("Staff profile retrieved.", AuthDtos.StaffProfileDto.builder()
                .id(principal.id())
                .username(principal.subject())
                .fullName(principal.displayName())
                .roles(principal.roles())
                .active(true)
                .build());
    }
}
