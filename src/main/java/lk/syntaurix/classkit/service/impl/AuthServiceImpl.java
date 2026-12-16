package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.client.OtpServiceClient;
import lk.syntaurix.classkit.client.SmsProviderClient;
import lk.syntaurix.classkit.config.AppProperties;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.OtpChallenge;
import lk.syntaurix.classkit.entity.RefreshToken;
import lk.syntaurix.classkit.entity.StaffUser;
import lk.syntaurix.classkit.enums.StaffRole;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.mappers.ClassKitMapper;
import lk.syntaurix.classkit.repo.CustomerRepository;
import lk.syntaurix.classkit.repo.OtpChallengeRepository;
import lk.syntaurix.classkit.repo.RefreshTokenRepository;
import lk.syntaurix.classkit.repo.StaffUserRepository;
import lk.syntaurix.classkit.security.AuthenticatedPrincipal;
import lk.syntaurix.classkit.security.JwtService;
import lk.syntaurix.classkit.service.AuthService;
import lk.syntaurix.classkit.util.HashUtil;
import lk.syntaurix.classkit.util.PhoneNumberUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppProperties appProperties;
    private final OtpChallengeRepository otpChallengeRepository;
    private final CustomerRepository customerRepository;
    private final StaffUserRepository staffUserRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final SmsProviderClient smsProviderClient;
    private final OtpServiceClient otpServiceClient;
    private final ClassKitMapper mapper;

    @Override
    @Transactional
    public AuthDtos.OtpSendResponse sendOtp(AuthDtos.OtpSendRequest request) {
        String mobile = PhoneNumberUtil.normalizeSriLankaMobile(request.getMobileNumber());
        Instant now = Instant.now();

        Instant windowStart = now.minusSeconds(appProperties.getOtp().getRateLimitWindowSeconds());
        long recentCount = otpChallengeRepository.countByMobileNumberAndCreatedAtAfter(mobile, windowStart);
        if (recentCount >= appProperties.getOtp().getRateLimitMaxRequests()) {
            throw ApiException.tooManyRequests(
                    "OTP_RATE_LIMITED",
                    "Too many OTP requests. Please wait before trying again.",
                    appProperties.getOtp().getRateLimitWindowSeconds()
            );
        }

        Optional<OtpChallenge> latest = otpChallengeRepository.findTopByMobileNumberOrderByCreatedAtDesc(mobile);
        if (latest.isPresent() && !latest.get().isConsumed() && latest.get().getResendAvailableAt().isAfter(now)) {
            long waitSec = Math.max(1, latest.get().getResendAvailableAt().getEpochSecond() - now.getEpochSecond());
            throw ApiException.tooManyRequests(
                    "OTP_RESEND_COOLDOWN",
                    "Please wait before requesting another OTP.",
                    waitSec
            );
        }

        return createAndDispatchChallenge(mobile, now);
    }

    @Override
    @Transactional
    public AuthDtos.OtpSendResponse resendOtp(AuthDtos.OtpResendRequest request) {
        OtpChallenge prev = otpChallengeRepository.findByChallengeId(request.getChallengeId())
                .orElseThrow(() -> ApiException.notFound("OTP_CHALLENGE_NOT_FOUND", "OTP session not found."));

        Instant now = Instant.now();
        if (prev.getResendAvailableAt().isAfter(now)) {
            long waitSec = Math.max(1, prev.getResendAvailableAt().getEpochSecond() - now.getEpochSecond());
            throw ApiException.tooManyRequests(
                    "OTP_RESEND_COOLDOWN",
                    "Please wait before resending the OTP.",
                    waitSec
            );
        }
        prev.setConsumed(true);
        otpChallengeRepository.save(prev);

        if (appProperties.getProviders().getOtp().isEnabled() && prev.getProviderRequestId() != null) {
            OtpServiceClient.OtpGatewaySendResult gw = otpServiceClient.resend(prev.getProviderRequestId());
            String challengeId = UUID.randomUUID().toString();
            OtpChallenge challenge = OtpChallenge.builder()
                    .challengeId(challengeId)
                    .providerRequestId(gw.requestId())
                    .mobileNumber(prev.getMobileNumber())
                    .otpHash("EXTERNAL")
                    .expiresAt(now.plusSeconds(gw.expiresInSeconds()))
                    .resendAvailableAt(now.plusSeconds(gw.resendAvailableInSeconds()))
                    .maxAttempts(appProperties.getOtp().getMaxAttempts())
                    .build();
            otpChallengeRepository.save(challenge);
            return AuthDtos.OtpSendResponse.builder()
                    .challengeId(challengeId)
                    .maskedMobile(gw.maskedRecipient())
                    .expiresInSeconds(gw.expiresInSeconds())
                    .resendAfterSeconds(gw.resendAvailableInSeconds())
                    .demoMode(false)
                    .build();
        }

        return createAndDispatchChallenge(prev.getMobileNumber(), now);
    }

    private AuthDtos.OtpSendResponse createAndDispatchChallenge(String mobile, Instant now) {
        if (appProperties.getProviders().getOtp().isEnabled()) {
            OtpServiceClient.OtpGatewaySendResult gw = otpServiceClient.send(mobile);
            String challengeId = UUID.randomUUID().toString();
            OtpChallenge challenge = OtpChallenge.builder()
                    .challengeId(challengeId)
                    .providerRequestId(gw.requestId())
                    .mobileNumber(mobile)
                    .otpHash("EXTERNAL")
                    .expiresAt(now.plusSeconds(gw.expiresInSeconds()))
                    .resendAvailableAt(now.plusSeconds(gw.resendAvailableInSeconds()))
                    .maxAttempts(appProperties.getOtp().getMaxAttempts())
                    .build();
            otpChallengeRepository.save(challenge);

            return AuthDtos.OtpSendResponse.builder()
                    .challengeId(challengeId)
                    .maskedMobile(gw.maskedRecipient())
                    .expiresInSeconds(gw.expiresInSeconds())
                    .resendAfterSeconds(gw.resendAvailableInSeconds())
                    .demoMode(false)
                    .build();
        }

        boolean demoMode = appProperties.getOtp().isDemoMode();
        String code = demoMode
                ? appProperties.getOtp().getDemoCode()
                : String.format("%06d", RANDOM.nextInt(1_000_000));

        boolean dispatched = smsProviderClient.sendOtp(mobile, code);
        if (!dispatched) {
            throw ApiException.serviceUnavailable("SMS_PROVIDER_UNAVAILABLE",
                    "SMS verification is currently unavailable. Please try again later.");
        }

        String challengeId = UUID.randomUUID().toString();
        OtpChallenge challenge = OtpChallenge.builder()
                .challengeId(challengeId)
                .mobileNumber(mobile)
                .otpHash(HashUtil.sha256(challengeId + ":" + code))
                .expiresAt(now.plusSeconds(appProperties.getOtp().getTtlSeconds()))
                .resendAvailableAt(now.plusSeconds(appProperties.getOtp().getResendCooldownSeconds()))
                .maxAttempts(appProperties.getOtp().getMaxAttempts())
                .build();
        otpChallengeRepository.save(challenge);

        return AuthDtos.OtpSendResponse.builder()
                .challengeId(challengeId)
                .maskedMobile(maskMobile(mobile))
                .expiresInSeconds(appProperties.getOtp().getTtlSeconds())
                .resendAfterSeconds(appProperties.getOtp().getResendCooldownSeconds())
                .demoMode(demoMode)
                .demoOtpHint(demoMode ? code : null)
                .build();
    }

    @Override
    @Transactional
    public AuthDtos.OtpVerifyResponse verifyOtp(AuthDtos.OtpVerifyRequest request) {
        OtpChallenge challenge = otpChallengeRepository.findByChallengeId(request.getChallengeId())
                .orElseThrow(() -> ApiException.badRequest("OTP_INVALID", "Invalid or expired verification code."));

        Instant now = Instant.now();
        if (challenge.isConsumed() || challenge.getExpiresAt().isBefore(now)) {
            throw ApiException.badRequest("OTP_EXPIRED", "Verification code has expired. Please request a new one.");
        }

        if (challenge.getAttempts() >= challenge.getMaxAttempts()) {
            challenge.setConsumed(true);
            otpChallengeRepository.save(challenge);
            throw ApiException.tooManyRequests("OTP_MAX_ATTEMPTS",
                    "Too many incorrect attempts. Please request a new verification code.", 60);
        }

        if (challenge.getProviderRequestId() != null) {
            boolean verified = otpServiceClient.validate(challenge.getProviderRequestId(), request.getOtpCode());
            if (!verified) {
                throw ApiException.badRequest("OTP_INVALID", "Incorrect verification code. Please try again.");
            }
        } else {
            String expectedHash = HashUtil.sha256(challenge.getChallengeId() + ":" + request.getOtpCode().trim());
            if (!expectedHash.equals(challenge.getOtpHash())) {
                challenge.setAttempts(challenge.getAttempts() + 1);
                if (challenge.getAttempts() >= challenge.getMaxAttempts()) {
                    challenge.setConsumed(true);
                }
                otpChallengeRepository.save(challenge);
                throw ApiException.badRequest("OTP_INVALID", "Incorrect verification code. Please try again.");
            }
        }

        challenge.setConsumed(true);
        Optional<Customer> existingCustomer = customerRepository.findByMobileNumber(challenge.getMobileNumber());
        if (existingCustomer.isPresent()) {
            Customer customer = existingCustomer.get();
            if (!customer.isActive()) {
                throw ApiException.forbidden("ACCOUNT_DISABLED", "This customer account is disabled.");
            }
            otpChallengeRepository.save(challenge);
            return AuthDtos.OtpVerifyResponse.builder()
                    .registrationRequired(false)
                    .tokens(issueCustomerTokens(customer))
                    .build();
        }

        String continuationToken = UUID.randomUUID().toString();
        challenge.setContinuationTokenHash(HashUtil.sha256(continuationToken));
        challenge.setContinuationExpiresAt(now.plusSeconds(600));
        otpChallengeRepository.save(challenge);

        return AuthDtos.OtpVerifyResponse.builder()
                .registrationRequired(true)
                .continuationToken(continuationToken)
                .build();
    }

    @Override
    @Transactional
    public AuthDtos.AuthTokensResponse registerCustomer(AuthDtos.CustomerRegisterRequest request) {
        String tokenHash = HashUtil.sha256(request.getContinuationToken().trim());
        Instant now = Instant.now();

        OtpChallenge challenge = otpChallengeRepository.findAll().stream()
                .filter(c -> tokenHash.equals(c.getContinuationTokenHash()))
                .findFirst()
                .orElseThrow(() -> ApiException.unauthorized("CONTINUATION_INVALID", "Registration session expired. Please verify your mobile again."));

        if (challenge.getContinuationExpiresAt() == null || challenge.getContinuationExpiresAt().isBefore(now)) {
            throw ApiException.unauthorized("CONTINUATION_EXPIRED", "Registration session expired. Please verify your mobile again.");
        }

        String rawPassword = request.getPassword() != null && !request.getPassword().isBlank()
                ? request.getPassword().trim()
                : null;
        Customer customer = customerRepository.findByMobileNumber(challenge.getMobileNumber())
                .orElseGet(() -> customerRepository.save(Customer.builder()
                        .mobileNumber(challenge.getMobileNumber())
                        .fullName(request.getFullName().trim())
                        .email(request.getEmail() != null && !request.getEmail().isBlank() ? request.getEmail().trim() : null)
                        .passwordHash(rawPassword != null ? passwordEncoder.encode(rawPassword) : null)
                        .preferredLanguage("si".equalsIgnoreCase(request.getPreferredLanguage()) ? "si" : "en")
                        .active(true)
                        .build()));

        if (rawPassword != null) {
            if (customer.getPasswordHash() == null) {
                customer.setPasswordHash(passwordEncoder.encode(rawPassword));
                customerRepository.save(customer);
            }
            smsProviderClient.sendSms(
                    customer.getMobileNumber(),
                    "Welcome to ClassKit! Your account password is: " + rawPassword
            );
        }

        challenge.setContinuationTokenHash(null);
        challenge.setContinuationExpiresAt(null);
        otpChallengeRepository.save(challenge);

        return issueCustomerTokens(customer);
    }

    @Override
    @Transactional
    public AuthDtos.AuthTokensResponse loginWithMobile(AuthDtos.MobileLoginRequest request) {
        String mobile = PhoneNumberUtil.normalizeSriLankaMobile(request.getMobileNumber());
        Customer customer = customerRepository.findByMobileNumber(mobile)
                .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid mobile number or password."));
        if (!customer.isActive()) {
            throw ApiException.forbidden("ACCOUNT_DISABLED", "This customer account is disabled.");
        }
        if (customer.getPasswordHash() == null || !passwordEncoder.matches(request.getPassword(), customer.getPasswordHash())) {
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid mobile number or password.");
        }
        return issueCustomerTokens(customer);
    }

    @Override
    @Transactional
    public AuthDtos.OtpSendResponse forgotPasswordMobile(AuthDtos.OtpSendRequest request) {
        String mobile = PhoneNumberUtil.normalizeSriLankaMobile(request.getMobileNumber());
        customerRepository.findByMobileNumber(mobile)
                .orElseThrow(() -> ApiException.notFound("ACCOUNT_NOT_FOUND", "No account found for this mobile number."));
        return createAndDispatchChallenge(mobile, Instant.now());
    }

    @Override
    @Transactional
    public void resetPasswordMobile(AuthDtos.MobileResetPasswordRequest request) {
        OtpChallenge challenge = otpChallengeRepository.findByChallengeId(request.getChallengeId())
                .orElseThrow(() -> ApiException.badRequest("OTP_INVALID", "Invalid or expired verification code."));

        Instant now = Instant.now();
        if (challenge.isConsumed() || challenge.getExpiresAt().isBefore(now)) {
            throw ApiException.badRequest("OTP_EXPIRED", "Verification code has expired. Please request a new one.");
        }
        if (challenge.getProviderRequestId() != null) {
            boolean verified = otpServiceClient.validate(challenge.getProviderRequestId(), request.getOtpCode());
            if (!verified) {
                throw ApiException.badRequest("OTP_INVALID", "Incorrect verification code. Please try again.");
            }
        } else {
            String expectedHash = HashUtil.sha256(challenge.getChallengeId() + ":" + request.getOtpCode().trim());
            if (!expectedHash.equals(challenge.getOtpHash())) {
                throw ApiException.badRequest("OTP_INVALID", "Incorrect verification code. Please try again.");
            }
        }

        challenge.setConsumed(true);
        otpChallengeRepository.save(challenge);

        Customer customer = customerRepository.findByMobileNumber(challenge.getMobileNumber())
                .orElseThrow(() -> ApiException.notFound("ACCOUNT_NOT_FOUND", "Customer account not found."));
        String cleanPassword = request.getNewPassword().trim();
        customer.setPasswordHash(passwordEncoder.encode(cleanPassword));
        customerRepository.save(customer);

        smsProviderClient.sendSms(
                customer.getMobileNumber(),
                "Your ClassKit password has been updated. Password: " + cleanPassword
        );
    }

    @Override
    @Transactional
    public AuthDtos.AuthTokensResponse refreshCustomer(AuthDtos.RefreshRequest request) {
        RefreshToken rt = validateAndRotateRefresh(request.getRefreshToken(), "CUSTOMER");
        Customer customer = customerRepository.findById(rt.getPrincipalId())
                .orElseThrow(() -> ApiException.unauthorized("SESSION_INVALID", "Customer session is no longer valid."));
        if (!customer.isActive()) {
            throw ApiException.forbidden("ACCOUNT_DISABLED", "This customer account is disabled.");
        }
        return issueCustomerTokens(customer);
    }

    @Override
    @Transactional
    public void logoutCustomer(AuthDtos.RefreshRequest request) {
        revokeToken(request.getRefreshToken());
    }

    @Override
    @Transactional
    public AuthDtos.EmailAuthActionResponse registerWithEmail(AuthDtos.EmailRegisterRequest request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        if (customerRepository.findByEmailIgnoreCase(cleanEmail).isPresent()) {
            throw ApiException.badRequest("EMAIL_EXISTS", "An account with this email already exists. Please sign in.");
        }
        String normalizedMobile = null;
        if (request.getMobileNumber() != null && !request.getMobileNumber().isBlank()) {
            normalizedMobile = PhoneNumberUtil.normalizeSriLankaMobile(request.getMobileNumber());
            if (customerRepository.findByMobileNumber(normalizedMobile).isPresent()) {
                throw ApiException.badRequest("MOBILE_EXISTS", "This mobile number is already linked to another account.");
            }
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        Customer customer = customerRepository.save(Customer.builder()
                .fullName(request.getFullName().trim())
                .email(cleanEmail)
                .mobileNumber(normalizedMobile)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .preferredLanguage("si".equalsIgnoreCase(request.getPreferredLanguage()) ? "si" : "en")
                .emailVerified(false)
                .verificationCodeHash(HashUtil.sha256(cleanEmail + ":" + code))
                .verificationExpiresAt(Instant.now().plusSeconds(900))
                .active(true)
                .build());

        AuthDtos.AuthTokensResponse tokens = issueCustomerTokens(customer);
        return AuthDtos.EmailAuthActionResponse.builder()
                .email(cleanEmail)
                .verificationRequired(true)
                .demoCodeHint(code)
                .tokens(tokens)
                .build();
    }

    @Override
    @Transactional
    public AuthDtos.AuthTokensResponse loginWithEmail(AuthDtos.EmailLoginRequest request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        Customer customer = customerRepository.findByEmailIgnoreCase(cleanEmail)
                .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password."));
        if (!customer.isActive()) {
            throw ApiException.forbidden("ACCOUNT_DISABLED", "This customer account is disabled.");
        }
        if (customer.getPasswordHash() == null || !passwordEncoder.matches(request.getPassword(), customer.getPasswordHash())) {
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password.");
        }
        return issueCustomerTokens(customer);
    }

    @Override
    @Transactional
    public AuthDtos.AuthTokensResponse verifyEmail(AuthDtos.EmailVerifyRequest request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        Customer customer = customerRepository.findByEmailIgnoreCase(cleanEmail)
                .orElseThrow(() -> ApiException.badRequest("EMAIL_NOT_FOUND", "Account not found for this email."));
        if (customer.getVerificationExpiresAt() == null || customer.getVerificationExpiresAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("CODE_EXPIRED", "Verification code has expired. Please request a new one.");
        }
        String expected = HashUtil.sha256(cleanEmail + ":" + request.getCode().trim());
        if (!expected.equals(customer.getVerificationCodeHash())) {
            throw ApiException.badRequest("CODE_INVALID", "Incorrect verification code.");
        }
        customer.setEmailVerified(true);
        customer.setVerificationCodeHash(null);
        customer.setVerificationExpiresAt(null);
        customerRepository.save(customer);
        return issueCustomerTokens(customer);
    }

    @Override
    @Transactional
    public AuthDtos.EmailAuthActionResponse resendEmailVerification(AuthDtos.ForgotPasswordRequest request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        Customer customer = customerRepository.findByEmailIgnoreCase(cleanEmail)
                .orElseThrow(() -> ApiException.badRequest("EMAIL_NOT_FOUND", "Account not found for this email."));
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        customer.setVerificationCodeHash(HashUtil.sha256(cleanEmail + ":" + code));
        customer.setVerificationExpiresAt(Instant.now().plusSeconds(900));
        customerRepository.save(customer);
        return AuthDtos.EmailAuthActionResponse.builder()
                .email(cleanEmail)
                .verificationRequired(!customer.isEmailVerified())
                .demoCodeHint(code)
                .build();
    }

    @Override
    @Transactional
    public AuthDtos.EmailAuthActionResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        Optional<Customer> opt = customerRepository.findByEmailIgnoreCase(cleanEmail);
        String demoHint = null;
        if (opt.isPresent()) {
            Customer customer = opt.get();
            String code = String.format("%06d", RANDOM.nextInt(1_000_000));
            customer.setResetCodeHash(HashUtil.sha256(cleanEmail + ":" + code));
            customer.setResetExpiresAt(Instant.now().plusSeconds(900));
            customerRepository.save(customer);
            demoHint = code;
        }
        return AuthDtos.EmailAuthActionResponse.builder()
                .email(cleanEmail)
                .verificationRequired(true)
                .demoCodeHint(demoHint)
                .build();
    }

    @Override
    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        Customer customer = customerRepository.findByEmailIgnoreCase(cleanEmail)
                .orElseThrow(() -> ApiException.badRequest("RESET_INVALID", "Invalid or expired reset code."));
        if (customer.getResetExpiresAt() == null || customer.getResetExpiresAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("RESET_EXPIRED", "Reset code has expired. Please request a new one.");
        }
        String expected = HashUtil.sha256(cleanEmail + ":" + request.getCode().trim());
        if (!expected.equals(customer.getResetCodeHash())) {
            throw ApiException.badRequest("RESET_INVALID", "Invalid reset code.");
        }
        customer.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        customer.setResetCodeHash(null);
        customer.setResetExpiresAt(null);
        customerRepository.save(customer);
    }

    @Override
    @Transactional
    public void changeCustomerPassword(Long customerId, AuthDtos.ChangePasswordRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND", "Customer not found."));
        if (customer.getPasswordHash() != null && !customer.getPasswordHash().isBlank()) {
            if (request.getCurrentPassword() == null || !passwordEncoder.matches(request.getCurrentPassword(), customer.getPasswordHash())) {
                throw ApiException.badRequest("INVALID_PASSWORD", "Current password is incorrect.");
            }
        }
        customer.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        customerRepository.save(customer);
    }

    @Override
    @Transactional
    public AuthDtos.AuthTokensResponse loginStaff(AuthDtos.StaffLoginRequest request) {
        StaffUser staff = staffUserRepository.findByUsername(request.getUsername().trim().toLowerCase())
                .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid username or password."));

        if (!staff.isActive()) {
            throw ApiException.forbidden("ACCOUNT_DISABLED", "This staff account is disabled.");
        }
        if (!passwordEncoder.matches(request.getPassword(), staff.getPasswordHash())) {
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid username or password.");
        }
        return issueStaffTokens(staff);
    }

    @Override
    @Transactional
    public AuthDtos.AuthTokensResponse refreshStaff(AuthDtos.RefreshRequest request) {
        RefreshToken rt = validateAndRotateRefresh(request.getRefreshToken(), "STAFF");
        StaffUser staff = staffUserRepository.findById(rt.getPrincipalId())
                .orElseThrow(() -> ApiException.unauthorized("SESSION_INVALID", "Staff session is no longer valid."));
        if (!staff.isActive()) {
            throw ApiException.forbidden("ACCOUNT_DISABLED", "This staff account is disabled.");
        }
        return issueStaffTokens(staff);
    }

    @Override
    @Transactional
    public void logoutStaff(AuthDtos.RefreshRequest request) {
        revokeToken(request.getRefreshToken());
    }

    private RefreshToken validateAndRotateRefresh(String rawToken, String expectedType) {
        String hash = HashUtil.sha256(rawToken.trim());
        RefreshToken rt = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> ApiException.unauthorized("SESSION_INVALID", "Invalid refresh token."));
        if (rt.isRevoked() || !expectedType.equals(rt.getPrincipalType()) || rt.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("SESSION_EXPIRED", "Your session has expired. Please sign in again.");
        }
        rt.setRevoked(true);
        refreshTokenRepository.save(rt);
        return rt;
    }

    private void revokeToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        refreshTokenRepository.findByTokenHash(HashUtil.sha256(rawToken.trim()))
                .ifPresent(rt -> {
                    rt.setRevoked(true);
                    refreshTokenRepository.save(rt);
                });
    }

    private AuthDtos.AuthTokensResponse issueCustomerTokens(Customer customer) {
        AuthenticatedPrincipal principal = new AuthenticatedPrincipal(
                "CUSTOMER",
                customer.getId(),
                customer.getMobileNumber() != null ? customer.getMobileNumber() : customer.getEmail(),
                customer.getFullName(),
                Set.of("CUSTOMER")
        );
        String access = jwtService.generateAccessToken(principal);
        String rawRefresh = createRefreshToken("CUSTOMER", customer.getId());
        return AuthDtos.AuthTokensResponse.builder()
                .accessToken(access)
                .refreshToken(rawRefresh)
                .expiresInSeconds(appProperties.getSecurity().getAccessTokenTtlMinutes() * 60L)
                .principalType("CUSTOMER")
                .customer(mapper.toCustomerProfile(customer))
                .build();
    }

    private AuthDtos.AuthTokensResponse issueStaffTokens(StaffUser staff) {
        Set<String> roles = staff.getRoles().stream().map(StaffRole::name).collect(Collectors.toSet());
        AuthenticatedPrincipal principal = new AuthenticatedPrincipal(
                "STAFF",
                staff.getId(),
                staff.getUsername(),
                staff.getFullName(),
                roles
        );
        String access = jwtService.generateAccessToken(principal);
        String rawRefresh = createRefreshToken("STAFF", staff.getId());
        return AuthDtos.AuthTokensResponse.builder()
                .accessToken(access)
                .refreshToken(rawRefresh)
                .expiresInSeconds(appProperties.getSecurity().getAccessTokenTtlMinutes() * 60L)
                .principalType("STAFF")
                .staff(mapper.toStaffProfile(staff))
                .build();
    }

    private String createRefreshToken(String principalType, Long principalId) {
        String raw = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken entity = RefreshToken.builder()
                .tokenHash(HashUtil.sha256(raw))
                .principalType(principalType)
                .principalId(principalId)
                .expiresAt(Instant.now().plusSeconds(appProperties.getSecurity().getRefreshTokenTtlDays() * 86400L))
                .revoked(false)
                .build();
        refreshTokenRepository.save(entity);
        return raw;
    }

    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 6) return "***";
        return mobile.substring(0, 4) + "****" + mobile.substring(mobile.length() - 3);
    }
}
