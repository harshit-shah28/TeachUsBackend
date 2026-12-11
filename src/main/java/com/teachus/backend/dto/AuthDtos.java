package com.teachus.backend.dto;

import com.teachus.backend.validation.StrongPassword;
import com.teachus.backend.validation.ValidRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AuthDtos {

    private AuthDtos() {
    }

    @Schema(description = "Login request using college-issued credentials")
    public record LoginRequest(
        @Schema(example = "student1")
        @NotBlank(message = "Username or email is required.")
        @Size(min = 3, max = 180, message = "Username or email must be between 3 and 180 characters.")
        String username,

        @Schema(example = "Pass@1234")
        @NotBlank(message = "Password is required.")
        @Size(min = 6, max = 72, message = "Password must be between 6 and 72 characters.")
        String password,

        @Schema(example = "STUDENT", nullable = true)
        @ValidRole
        String expectedRole
    ) {}

    @Schema(description = "JWT authentication response with role and college context")
    public record LoginResponse(
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        String userId,
        String role,
        String displayName,
        String collegeId,
        String collegeName,
        String collegeTimezone,
        String dateFormat,
        String timeFormat,
        double minAttendancePercentage,
        List<PortalDtos.WardSummaryDto> wards,
        String activeWardId
    ) {}

    @Schema(description = "Refresh token rotation request")
    public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token is required.")
        String refreshToken
    ) {}

    @Schema(description = "Logout request with optional refresh token to revoke")
    public record LogoutRequest(
        String refreshToken
    ) {}

    @Schema(description = "Forgot password initiation request")
    public record ForgotPasswordRequest(
        @Schema(example = "student1@teachus.edu")
        @NotBlank(message = "Username or email is required.")
        @Size(min = 3, max = 180)
        String identifier,

        @Schema(example = "STUDENT", nullable = true)
        @ValidRole
        String role
    ) {}

    @Schema(description = "Forgot password OTP challenge response")
    public record ForgotPasswordResponse(
        String maskedDestination,
        String verificationToken,
        int expiresInSeconds
    ) {}

    @Schema(description = "OTP verification request")
    public record VerifyOtpRequest(
        @NotBlank(message = "Identifier is required.")
        String identifier,

        @NotBlank(message = "OTP is required.")
        @Pattern(regexp = "^[0-9]{6}$", message = "OTP must be a 6-digit numeric code.")
        String otp,

        @NotBlank(message = "Verification token is required.")
        String verificationToken
    ) {}

    @Schema(description = "OTP verification response issuing reset token")
    public record VerifyOtpResponse(
        String resetToken
    ) {}

    @Schema(description = "Password reset completion request")
    public record ResetPasswordRequest(
        @NotBlank(message = "Reset token is required.")
        String resetToken,

        @NotBlank(message = "New password is required.")
        @StrongPassword
        String newPassword
    ) {}

    @Schema(description = "Authenticated password change request")
    public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required.")
        String currentPassword,

        @NotBlank(message = "New password is required.")
        @StrongPassword
        String newPassword
    ) {}

    @Schema(description = "FCM push token registration request")
    public record FcmTokenRequest(
        @NotBlank(message = "FCM token is required.")
        @Size(max = 512)
        String token,

        @Size(max = 32)
        String platform
    ) {}

    @Schema(description = "Authenticated current user context (/api/v1/auth/me)")
    public record UserMeResponse(
        String userId,
        String username,
        String email,
        String displayName,
        String role,
        String collegeId,
        String collegeName,
        String collegeTimezone,
        String dateFormat,
        String timeFormat,
        double minAttendancePercentage,
        boolean active,
        List<PortalDtos.WardSummaryDto> wards,
        String activeWardId,
        PortalDtos.StudentProfileDto studentProfile,
        PortalDtos.ParentProfileDto parentProfile
    ) {}
}