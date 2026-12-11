package com.teachus.backend.service;

import com.teachus.backend.config.JwtProperties;
import com.teachus.backend.dto.AuthDtos;
import com.teachus.backend.dto.PortalDtos;
import com.teachus.backend.entity.*;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.*;
import com.teachus.backend.security.JwtService;
import com.teachus.backend.security.LoginAttemptService;
import com.teachus.backend.security.TeachUsUserDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int OTP_EXPIRY_SECONDS = 600;
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final ParentRepository parentRepository;
    private final StudentParentMappingRepository mappingRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserFcmTokenRepository fcmTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final LoginAttemptService loginAttemptService;
    private final PortalMapper portalMapper;
    private final OtpDispatcher otpDispatcher;

    @Transactional(noRollbackFor = ApiException.class)
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request, String clientIp) {
        String identifier = request.username().trim();
        loginAttemptService.assertNotBlocked(identifier, clientIp);

        User user = userRepository.findByIdentifier(identifier).orElse(null);
        if (user == null) {
            loginAttemptService.recordFailure(identifier, clientIp);
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid username or password.");
        }

        if (!identifier.equalsIgnoreCase(user.getUsername())) {
            loginAttemptService.assertNotBlocked(user.getUsername(), clientIp);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(identifier, clientIp);
            if (!identifier.equalsIgnoreCase(user.getUsername())) {
                loginAttemptService.recordFailure(user.getUsername(), clientIp);
            }
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid username or password.");
        }

        if (!user.isActive()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_DEACTIVATED,
                    "Your account has been deactivated. Contact your college administrator."
            );
        }

        if (!user.getCollege().isActive()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_DEACTIVATED,
                    "Your college portal is currently inactive. Contact your college administrator."
            );
        }

        if (user.isAccountLocked()) {
            if (user.getLockedUntil() == null || Instant.now().isBefore(user.getLockedUntil())) {
                throw new ApiException(
                        HttpStatus.LOCKED,
                        ErrorCode.ACCOUNT_LOCKED,
                        "Your account is temporarily locked. Contact your college administrator."
                );
            }
            user.setAccountLocked(false);
            user.setLockedUntil(null);
        }

        if (request.expectedRole() != null && !request.expectedRole().isBlank()) {
            if (!user.getRole().getName().name().equalsIgnoreCase(request.expectedRole().trim())) {
                throw new ApiException(
                        HttpStatus.FORBIDDEN,
                        ErrorCode.ROLE_FORBIDDEN,
                        "This account is not authorized for the selected portal role."
                );
            }
        }

        loginAttemptService.recordSuccess(identifier, clientIp);
        if (!identifier.equalsIgnoreCase(user.getUsername())) {
            loginAttemptService.recordSuccess(user.getUsername(), clientIp);
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return issueTokensForUser(user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthDtos.LoginResponse refresh(AuthDtos.RefreshTokenRequest request) {
        String rawRefreshToken = request.refreshToken().trim();
        Claims claims;
        try {
            claims = jwtService.parseAndValidate(rawRefreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, "Refresh token is invalid or expired.");
        }

        if (!jwtService.isRefreshToken(claims)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.TOKEN_REVOKED, "Invalid refresh token type.");
        }

        String tokenHash = TokenHashUtil.sha256(rawRefreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        ErrorCode.SESSION_EXPIRED,
                        "Session has expired. Please sign in again."
                ));

        Instant now = Instant.now();
        if (stored.isRevoked()) {
            refreshTokenRepository.revokeAllActiveByUserId(stored.getUser().getId(), now);
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.TOKEN_REVOKED, "Refresh token has already been revoked.");
        }

        if (stored.getExpiresAt().isBefore(now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, "Refresh token has expired.");
        }

        User user = userRepository.findById(stored.getUser().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, "User not found."));

        if (!user.isActive() || !user.getCollege().isActive()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_DEACTIVATED,
                    "Your account has been deactivated. Contact your college administrator."
            );
        }

        if (user.isAccountLocked() && (user.getLockedUntil() == null || now.isBefore(user.getLockedUntil()))) {
            throw new ApiException(
                    HttpStatus.LOCKED,
                    ErrorCode.ACCOUNT_LOCKED,
                    "Your account is temporarily locked. Contact your college administrator."
            );
        }

        stored.setRevoked(true);
        stored.setRevokedAt(now);
        refreshTokenRepository.save(stored);

        return issueTokensForUser(user);
    }

    @Transactional
    public void logout(TeachUsUserDetails userDetails, String accessToken, AuthDtos.LogoutRequest logoutRequest) {
        Instant now = Instant.now();
        User userRef = userRepository.getReferenceById(userDetails.getUserId());

        if (accessToken != null && !accessToken.isBlank()) {
            try {
                Claims claims = jwtService.parseAndValidate(accessToken);
                String jti = claims.getId();
                if (jti != null && !revokedTokenRepository.existsByJti(jti)) {
                    RevokedToken revoked = new RevokedToken();
                    revoked.setJti(jti);
                    revoked.setUser(userRef);
                    revoked.setExpiresAt(claims.getExpiration().toInstant());
                    revoked.setRevokedAt(now);
                    revoked.setReason("LOGOUT");
                    revokedTokenRepository.save(revoked);
                }
            } catch (JwtException | IllegalArgumentException ignored) {
            }
        }

        if (logoutRequest != null && logoutRequest.refreshToken() != null && !logoutRequest.refreshToken().isBlank()) {
            refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(logoutRequest.refreshToken().trim()))
                    .ifPresent(rt -> {
                        if (rt.getUser().getId().equals(userDetails.getUserId()) && !rt.isRevoked()) {
                            rt.setRevoked(true);
                            rt.setRevokedAt(now);
                            refreshTokenRepository.save(rt);
                        }
                    });
        }
        refreshTokenRepository.revokeAllActiveByUserId(userDetails.getUserId(), now);
    }
    @Transactional
    public AuthDtos.ForgotPasswordResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        String identifier = request.identifier().trim();
        User user = userRepository.findByIdentifier(identifier).orElse(null);

        if (user == null || !user.isActive() || !user.getCollege().isActive()
                || (request.role() != null && !request.role().isBlank()
                && !user.getRole().getName().name().equalsIgnoreCase(request.role().trim()))) {
            return new AuthDtos.ForgotPasswordResponse(
                    maskGenericIdentifier(identifier),
                    UUID.randomUUID().toString(),
                    OTP_EXPIRY_SECONDS
            );
        }

        Instant now = Instant.now();
        passwordResetTokenRepository.invalidateActiveTokensForUser(user.getId(), now);

        String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        String verificationToken = UUID.randomUUID().toString();

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setVerificationToken(verificationToken);
        resetToken.setOtpHash(passwordEncoder.encode(otp));
        resetToken.setExpiresAt(now.plusSeconds(OTP_EXPIRY_SECONDS));
        passwordResetTokenRepository.save(resetToken);

        String masked = maskEmail(user.getEmail());
        otpDispatcher.dispatchPasswordResetOtp(user.getEmail(), masked, otp);
        return new AuthDtos.ForgotPasswordResponse(masked, verificationToken, OTP_EXPIRY_SECONDS);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthDtos.VerifyOtpResponse verifyOtp(AuthDtos.VerifyOtpRequest request) {
        PasswordResetToken prt = passwordResetTokenRepository.findByVerificationToken(request.verificationToken().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Invalid or expired verification code."));

        Instant now = Instant.now();
        if (prt.getUsedAt() != null || prt.getVerifiedAt() != null
                || prt.getExpiresAt().isBefore(now) || prt.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Verification code has expired or exceeded attempts.");
        }

        User user = prt.getUser();
        if (!user.isActive() || !user.getCollege().isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Verification code has expired or is no longer valid.");
        }
        String id = request.identifier().trim();
        if (!user.getUsername().equalsIgnoreCase(id) && !user.getEmail().equalsIgnoreCase(id)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Invalid verification request.");
        }

        prt.setAttempts(prt.getAttempts() + 1);
        if (!passwordEncoder.matches(request.otp().trim(), prt.getOtpHash())) {
            passwordResetTokenRepository.save(prt);
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Invalid verification code.");
        }

        String resetToken = UUID.randomUUID() + "-" + UUID.randomUUID();
        prt.setVerifiedAt(now);
        prt.setResetToken(resetToken);
        passwordResetTokenRepository.save(prt);

        return new AuthDtos.VerifyOtpResponse(resetToken);
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        PasswordResetToken prt = passwordResetTokenRepository.findByResetToken(request.resetToken().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Invalid or expired password reset token."));

        Instant now = Instant.now();
        if (prt.getVerifiedAt() == null || prt.getUsedAt() != null || prt.getExpiresAt().isBefore(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Password reset token has expired.");
        }

        User user = prt.getUser();
        if (!user.isActive() || !user.getCollege().isActive()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_DEACTIVATED,
                    "Your account has been deactivated. Contact your college administrator."
            );
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        prt.setUsedAt(now);
        passwordResetTokenRepository.save(prt);
        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
    }

    @Transactional
    public void changePassword(TeachUsUserDetails userDetails, AuthDtos.ChangePasswordRequest request) {
        User user = userRepository.findById(userDetails.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, "User not found."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_CREDENTIALS, "Current password is incorrect.");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR, "New password must be different from your current password.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserMeResponse getCurrentUser(TeachUsUserDetails userDetails) {
        User user = userRepository.findById(userDetails.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, "User not found."));

        College college = user.getCollege();
        List<PortalDtos.WardSummaryDto> wards = List.of();
        String activeWardId = null;
        PortalDtos.StudentProfileDto studentProfile = null;
        PortalDtos.ParentProfileDto parentProfile = null;

        if (user.getRole().getName() == Role.RoleName.STUDENT) {
            studentProfile = studentRepository.findByUserId(user.getId())
                    .map(s -> portalMapper.toStudentProfile(s, true))
                    .orElse(null);
        } else if (user.getRole().getName() == Role.RoleName.PARENT) {
            Parent parent = parentRepository.findByUserId(user.getId()).orElse(null);
            if (parent != null) {
                List<StudentParentMapping> mappings = getAuthorizedMappings(parent);
                parentProfile = portalMapper.toParentProfile(parent, mappings);
                wards = parentProfile.wards();
                if (!wards.isEmpty()) {
                    activeWardId = wards.get(0).studentId();
                }
            }
        }

        return new AuthDtos.UserMeResponse(
                user.getPublicId(),
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole().getName().name(),
                college.getCode(),
                college.getName(),
                college.getTimezone(),
                college.getDateFormat(),
                college.getTimeFormat(),
                college.getMinAttendancePercentage().doubleValue(),
                user.isActive(),
                wards,
                activeWardId,
                studentProfile,
                parentProfile
        );
    }

    @Transactional
    public void registerFcmToken(TeachUsUserDetails userDetails, AuthDtos.FcmTokenRequest request) {
        User userRef = userRepository.getReferenceById(userDetails.getUserId());
        String token = request.token().trim();
        String platform = (request.platform() == null || request.platform().isBlank()) ? "ANDROID" : request.platform().trim().toUpperCase();

        UserFcmToken entry = fcmTokenRepository.findByUserIdAndFcmToken(userDetails.getUserId(), token)
                .orElseGet(() -> {
                    UserFcmToken created = new UserFcmToken();
                    created.setUser(userRef);
                    created.setFcmToken(token);
                    return created;
                });
        entry.setPlatform(platform);
        entry.setActive(true);
        fcmTokenRepository.save(entry);
    }

    private AuthDtos.LoginResponse issueTokensForUser(User user) {
        TeachUsUserDetails principal = new TeachUsUserDetails(user);
        JwtService.GeneratedToken access = jwtService.generateAccessToken(principal);
        JwtService.GeneratedToken refresh = jwtService.generateRefreshToken(principal);

        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(TokenHashUtil.sha256(refresh.token()));
        rt.setJti(refresh.jti());
        rt.setExpiresAt(refresh.expiresAt());
        rt.setRevoked(false);
        refreshTokenRepository.save(rt);

        List<PortalDtos.WardSummaryDto> wards = List.of();
        String activeWardId = null;
        if (user.getRole().getName() == Role.RoleName.PARENT) {
            Parent parent = parentRepository.findByUserId(user.getId()).orElse(null);
            if (parent != null) {
                wards = getAuthorizedMappings(parent)
                        .stream()
                        .map(m -> portalMapper.toWardSummary(m.getStudent()))
                        .toList();
                if (!wards.isEmpty()) {
                    activeWardId = wards.get(0).studentId();
                }
            }
        }

        College college = user.getCollege();
        return new AuthDtos.LoginResponse(
                access.token(),
                refresh.token(),
                jwtProperties.getAccessTokenExpirationSeconds(),
                user.getPublicId(),
                user.getRole().getName().name(),
                user.getDisplayName(),
                college.getCode(),
                college.getName(),
                college.getTimezone(),
                college.getDateFormat(),
                college.getTimeFormat(),
                college.getMinAttendancePercentage().doubleValue(),
                wards,
                activeWardId
        );
    }

    private List<StudentParentMapping> getAuthorizedMappings(Parent parent) {
        return mappingRepository.findByParentIdAndActiveTrueOrderByPrimaryContactDescIdAsc(parent.getId())
                .stream()
                .filter(m -> isMappingAccessible(parent, m))
                .toList();
    }

    private boolean isMappingAccessible(Parent parent, StudentParentMapping mapping) {
        return mapping.getStudent().getCollege().getId().equals(parent.getCollege().getId())
                && mapping.getStudent().getCollege().isActive()
                && mapping.getStudent().getUser().isActive();
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + (at >= 0 ? email.substring(at) : "");
        }
        return email.charAt(0) + "***" + email.substring(at - 1);
    }

    private String maskGenericIdentifier(String identifier) {
        if (identifier.contains("@")) {
            return maskEmail(identifier);
        }
        return identifier.charAt(0) + "***";
    }
}