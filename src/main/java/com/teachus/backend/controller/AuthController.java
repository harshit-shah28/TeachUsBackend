package com.teachus.backend.controller;

import com.teachus.backend.dto.ApiErrorResponse;
import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.dto.AuthDtos;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "JWT login, token refresh, logout revocation, password reset, and user context")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Authenticate user and issue JWT tokens", description = "Public endpoint. Validates credentials, checks account status, enforces portal role if expectedRole is specified, and applies brute-force protection.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Authentication successful"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid credentials", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account deactivated or role mismatch", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "429", description = "Too many failed login attempts", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthDtos.LoginResponse>> login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        String clientIp = servletRequest.getRemoteAddr() != null ? servletRequest.getRemoteAddr() : "unknown";
        AuthDtos.LoginResponse data = authService.login(request, clientIp);
        return ResponseEntity.ok(ApiResponse.ok("Login successful.", data));
    }

    @Operation(summary = "Rotate refresh token and issue new access token")
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthDtos.LoginResponse>> refresh(
            @Valid @RequestBody AuthDtos.RefreshTokenRequest request
    ) {
        AuthDtos.LoginResponse data = authService.refresh(request);
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed.", data));
    }

    @Operation(summary = "Logout and revoke active access & refresh tokens", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestBody(required = false) AuthDtos.LogoutRequest request
    ) {
        String accessToken = (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7).trim()
                : null;
        authService.logout(userDetails, accessToken, request);
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully."));
    }

    @Operation(summary = "Initiate forgot-password OTP challenge")
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<AuthDtos.ForgotPasswordResponse>> forgotPassword(
            @Valid @RequestBody AuthDtos.ForgotPasswordRequest request
    ) {
        AuthDtos.ForgotPasswordResponse data = authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.ok("If an active account matches, a verification code has been sent.", data));
    }

    @Operation(summary = "Verify forgot-password OTP code and issue reset token")
    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<AuthDtos.VerifyOtpResponse>> verifyOtp(
            @Valid @RequestBody AuthDtos.VerifyOtpRequest request
    ) {
        AuthDtos.VerifyOtpResponse data = authService.verifyOtp(request);
        return ResponseEntity.ok(ApiResponse.ok("Verification code accepted.", data));
    }

    @Operation(summary = "Reset password using verified reset token")
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody AuthDtos.ResetPasswordRequest request
    ) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.ok("Password has been reset successfully."));
    }

    @Operation(summary = "Change password for authenticated user", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @Valid @RequestBody AuthDtos.ChangePasswordRequest request
    ) {
        authService.changePassword(userDetails, request);
        return ResponseEntity.ok(ApiResponse.ok("Password updated successfully."));
    }

    @Operation(summary = "Fetch current authenticated user profile and role context", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthDtos.UserMeResponse>> me(
            @AuthenticationPrincipal TeachUsUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Current user fetched.", authService.getCurrentUser(userDetails)));
    }
}