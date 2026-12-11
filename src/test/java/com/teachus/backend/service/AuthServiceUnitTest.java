package com.teachus.backend.service;

import com.teachus.backend.config.JwtProperties;
import com.teachus.backend.dto.AuthDtos;
import com.teachus.backend.entity.*;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.*;
import com.teachus.backend.security.JwtService;
import com.teachus.backend.security.LoginAttemptService;
import com.teachus.backend.security.TeachUsUserDetails;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceUnitTest {

    @Mock private UserRepository userRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private ParentRepository parentRepository;
    @Mock private StudentParentMappingRepository mappingRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private RevokedTokenRepository revokedTokenRepository;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private UserFcmTokenRepository fcmTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private LoginAttemptService loginAttemptService;
    @Mock private PortalMapper portalMapper;
    @Mock private OtpDispatcher otpDispatcher;

    private JwtProperties jwtProperties;
    private AuthService authService;
    private User studentUser;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties();
        jwtProperties.setAccessTokenExpirationSeconds(900);
        jwtProperties.setRefreshTokenExpirationSeconds(604800);

        authService = new AuthService(
                userRepository, studentRepository, parentRepository, mappingRepository,
                refreshTokenRepository, revokedTokenRepository, passwordResetTokenRepository,
                fcmTokenRepository, passwordEncoder, jwtService, jwtProperties,
                loginAttemptService, portalMapper, otpDispatcher
        );

        College college = new College();
        college.setCode("CLG-01");
        college.setName("Teach Us Tech");
        college.setTimezone("Asia/Kolkata");
        college.setDateFormat("dd MMM yyyy");
        college.setTimeFormat("hh:mm a");
        college.setMinAttendancePercentage(new BigDecimal("75.00"));

        Role role = new Role();
        role.setName(Role.RoleName.STUDENT);

        studentUser = new User();
        studentUser.setId(10L);
        studentUser.setPublicId("USR-STU-10");
        studentUser.setCollege(college);
        studentUser.setRole(role);
        studentUser.setUsername("student1");
        studentUser.setEmail("student1@teachus.edu");
        studentUser.setDisplayName("Aarav");
        studentUser.setPasswordHash("bcrypt-hash");
        studentUser.setActive(true);
    }

    @Test
    void login_success_issuesTokensAndRecordsSuccess() {
        when(userRepository.findByIdentifier("student1")).thenReturn(Optional.of(studentUser));
        when(passwordEncoder.matches("Pass@123", "bcrypt-hash")).thenReturn(true);
        when(jwtService.generateAccessToken(any())).thenReturn(new JwtService.GeneratedToken("access-jwt", "jti-a", Instant.now().plusSeconds(900)));
        when(jwtService.generateRefreshToken(any())).thenReturn(new JwtService.GeneratedToken("refresh-jwt", "jti-r", Instant.now().plusSeconds(604800)));

        AuthDtos.LoginResponse resp = authService.login(new AuthDtos.LoginRequest("student1", "Pass@123", "STUDENT"), "127.0.0.1");

        assertThat(resp.accessToken()).isEqualTo("access-jwt");
        assertThat(resp.refreshToken()).isEqualTo("refresh-jwt");
        assertThat(resp.role()).isEqualTo("STUDENT");
        verify(loginAttemptService).recordSuccess("student1", "127.0.0.1");
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void login_wrongPassword_recordsFailureAndThrowsUnauthorized() {
        when(userRepository.findByIdentifier("student1")).thenReturn(Optional.of(studentUser));
        when(passwordEncoder.matches("wrong", "bcrypt-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new AuthDtos.LoginRequest("student1", "wrong", "STUDENT"), "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);

        verify(loginAttemptService).recordFailure("student1", "127.0.0.1");
    }

    @Test
    void login_deactivatedUser_withValidPassword_throwsForbidden() {
        studentUser.setActive(false);
        when(userRepository.findByIdentifier("student1")).thenReturn(Optional.of(studentUser));
        when(passwordEncoder.matches("Pass@123", "bcrypt-hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new AuthDtos.LoginRequest("student1", "Pass@123", "STUDENT"), "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.ACCOUNT_DEACTIVATED);
    }

    @Test
    void login_deactivatedUser_withWrongPassword_returnsInvalidCredentialsWithoutEnumeration() {
        studentUser.setActive(false);
        when(userRepository.findByIdentifier("student1")).thenReturn(Optional.of(studentUser));
        when(passwordEncoder.matches("WrongPass", "bcrypt-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new AuthDtos.LoginRequest("student1", "WrongPass", "STUDENT"), "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    void login_roleMismatch_throwsRoleForbidden() {
        when(userRepository.findByIdentifier("student1")).thenReturn(Optional.of(studentUser));
        when(passwordEncoder.matches("Pass@123", "bcrypt-hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new AuthDtos.LoginRequest("student1", "Pass@123", "PARENT"), "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.ROLE_FORBIDDEN);
    }

    @Test
    void refresh_revokedTokenReuse_revokesAllUserTokensAndThrows() {
        Claims claims = mock(Claims.class);
        when(jwtService.parseAndValidate("old-refresh")).thenReturn(claims);
        when(jwtService.isRefreshToken(claims)).thenReturn(true);

        RefreshToken stored = new RefreshToken();
        stored.setUser(studentUser);
        stored.setRevoked(true);
        stored.setExpiresAt(Instant.now().plusSeconds(3600));
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> authService.refresh(new AuthDtos.RefreshTokenRequest("old-refresh")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.TOKEN_REVOKED);

        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(10L), any(Instant.class));
    }

    @Test
    void logout_savesRevokedAccessTokenAndRevokesAllRefreshTokens() {
        Claims claims = mock(Claims.class);
        when(claims.getId()).thenReturn("jti-access-1");
        when(claims.getExpiration()).thenReturn(java.util.Date.from(Instant.now().plusSeconds(300)));
        when(jwtService.parseAndValidate("access-1")).thenReturn(claims);
        when(revokedTokenRepository.existsByJti("jti-access-1")).thenReturn(false);
        when(userRepository.getReferenceById(10L)).thenReturn(studentUser);

        TeachUsUserDetails principal = new TeachUsUserDetails(studentUser);
        authService.logout(principal, "access-1", null);

        ArgumentCaptor<RevokedToken> captor = ArgumentCaptor.forClass(RevokedToken.class);
        verify(revokedTokenRepository).save(captor.capture());
        assertThat(captor.getValue().getJti()).isEqualTo("jti-access-1");
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(10L), any(Instant.class));
    }
}
