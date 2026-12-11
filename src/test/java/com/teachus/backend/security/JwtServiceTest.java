package com.teachus.backend.security;

import com.teachus.backend.config.JwtProperties;
import com.teachus.backend.entity.College;
import com.teachus.backend.entity.Role;
import com.teachus.backend.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(
            "teachus-unit-test-secret-key-256-bits-minimum-length".getBytes(StandardCharsets.UTF_8)
    );

    private JwtProperties createProps(long accessTtl, long refreshTtl, String issuer) {
        JwtProperties props = new JwtProperties();
        props.setSecret(TEST_SECRET);
        props.setIssuer(issuer);
        props.setAccessTokenExpirationSeconds(accessTtl);
        props.setRefreshTokenExpirationSeconds(refreshTtl);
        return props;
    }

    private TeachUsUserDetails samplePrincipal() {
        College college = new College();
        college.setId(7L);
        college.setCode("CLG-01");
        Role role = new Role();
        role.setName(Role.RoleName.STUDENT);

        User user = new User();
        user.setId(42L);
        user.setPublicId("USR-STU-42");
        user.setUsername("student42");
        user.setPasswordHash("hashed");
        user.setCollege(college);
        user.setRole(role);
        user.setActive(true);
        return new TeachUsUserDetails(user);
    }

    @Test
    void generateAndParseAccessAndRefreshTokens_containExpectedClaims() {
        JwtService jwtService = new JwtService(createProps(900, 604800, "teachus-test"));
        TeachUsUserDetails principal = samplePrincipal();

        JwtService.GeneratedToken access = jwtService.generateAccessToken(principal);
        JwtService.GeneratedToken refresh = jwtService.generateRefreshToken(principal);

        Claims accessClaims = jwtService.parseAndValidate(access.token());
        assertThat(accessClaims.getSubject()).isEqualTo("student42");
        assertThat(accessClaims.getId()).isEqualTo(access.jti());
        assertThat(jwtService.isAccessToken(accessClaims)).isTrue();
        assertThat(jwtService.isRefreshToken(accessClaims)).isFalse();
        assertThat(jwtService.extractUserId(accessClaims)).isEqualTo(42L);
        assertThat(accessClaims.get(JwtService.CLAIM_ROLE, String.class)).isEqualTo("STUDENT");
        assertThat(accessClaims.get(JwtService.CLAIM_COLLEGE_ID, Number.class).longValue()).isEqualTo(7L);

        Claims refreshClaims = jwtService.parseAndValidate(refresh.token());
        assertThat(jwtService.isRefreshToken(refreshClaims)).isTrue();
        assertThat(jwtService.isAccessToken(refreshClaims)).isFalse();
    }

    @Test
    void parseAndValidate_rejectsTamperedToken() {
        JwtService jwtService = new JwtService(createProps(900, 604800, "teachus-test"));
        String token = jwtService.generateAccessToken(samplePrincipal()).token();
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThatThrownBy(() -> jwtService.parseAndValidate(tampered))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void parseAndValidate_rejectsWrongIssuer() {
        JwtService issuerA = new JwtService(createProps(900, 604800, "issuer-a"));
        JwtService issuerB = new JwtService(createProps(900, 604800, "issuer-b"));

        String token = issuerA.generateAccessToken(samplePrincipal()).token();
        assertThatThrownBy(() -> issuerB.parseAndValidate(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void parseAndValidate_rejectsExpiredToken() {
        JwtService jwtService = new JwtService(createProps(-5, 604800, "teachus-test"));
        String expiredToken = jwtService.generateAccessToken(samplePrincipal()).token();

        assertThatThrownBy(() -> jwtService.parseAndValidate(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }
}
