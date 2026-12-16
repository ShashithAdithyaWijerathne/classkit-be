package lk.syntaurix.classkit.service;

import lk.syntaurix.classkit.dto.AuthDtos;

public interface AuthService {
    AuthDtos.OtpSendResponse sendOtp(AuthDtos.OtpSendRequest request);
    AuthDtos.OtpSendResponse resendOtp(AuthDtos.OtpResendRequest request);
    AuthDtos.OtpVerifyResponse verifyOtp(AuthDtos.OtpVerifyRequest request);
    AuthDtos.AuthTokensResponse registerCustomer(AuthDtos.CustomerRegisterRequest request);
    AuthDtos.AuthTokensResponse loginWithMobile(AuthDtos.MobileLoginRequest request);
    AuthDtos.OtpSendResponse forgotPasswordMobile(AuthDtos.OtpSendRequest request);
    void resetPasswordMobile(AuthDtos.MobileResetPasswordRequest request);
    AuthDtos.AuthTokensResponse refreshCustomer(AuthDtos.RefreshRequest request);
    void logoutCustomer(AuthDtos.RefreshRequest request);

    AuthDtos.EmailAuthActionResponse registerWithEmail(AuthDtos.EmailRegisterRequest request);
    AuthDtos.AuthTokensResponse loginWithEmail(AuthDtos.EmailLoginRequest request);
    AuthDtos.AuthTokensResponse verifyEmail(AuthDtos.EmailVerifyRequest request);
    AuthDtos.EmailAuthActionResponse resendEmailVerification(AuthDtos.ForgotPasswordRequest request);
    AuthDtos.EmailAuthActionResponse forgotPassword(AuthDtos.ForgotPasswordRequest request);
    void resetPassword(AuthDtos.ResetPasswordRequest request);
    void changeCustomerPassword(Long customerId, AuthDtos.ChangePasswordRequest request);

    AuthDtos.AuthTokensResponse loginStaff(AuthDtos.StaffLoginRequest request);
    AuthDtos.AuthTokensResponse refreshStaff(AuthDtos.RefreshRequest request);
    void logoutStaff(AuthDtos.RefreshRequest request);
}
