package com.teachus.backend.security;

import com.teachus.backend.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    public static final String CLAIM_USER_ID = "uid";
    public static final String CLAIM_PUBLIC_ID = "pid";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_COLLEGE_ID = "cid";
    public static final String CLAIM_TOKEN_TYPE = "type";
    public static final String TOKEN_TYPE_ACCESS = "ACCESS";
    public static final String TOKEN_TYPE_REFRESH = "REFRESH";

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.signingKey = Keys.hmacShaKeyFor(properties.resolveSecretBytes());
    }

    public GeneratedToken generateAccessToken(TeachUsUserDetails user) {
        return buildToken(user, TOKEN_TYPE_ACCESS, properties.getAccessTokenExpirationSeconds());
    }

    public GeneratedToken generateRefreshToken(TeachUsUserDetails user) {
        return buildToken(user, TOKEN_TYPE_REFRESH, properties.getRefreshTokenExpirationSeconds());
    }

    private GeneratedToken buildToken(TeachUsUserDetails user, String tokenType, long ttlSeconds) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(ttlSeconds);
        String jti = UUID.randomUUID().toString();

        String jwt = Jwts.builder()
                .id(jti)
                .subject(user.getUsername())
                .issuer(properties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .claim(CLAIM_USER_ID, user.getUserId())
                .claim(CLAIM_PUBLIC_ID, user.getPublicId())
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim(CLAIM_COLLEGE_ID, user.getCollegeId())
                .claim(CLAIM_TOKEN_TYPE, tokenType)
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        return new GeneratedToken(jwt, jti, expiresAt);
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(properties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isAccessToken(Claims claims) {
        return TOKEN_TYPE_ACCESS.equals(claims.get(CLAIM_TOKEN_TYPE, String.class));
    }

    public boolean isRefreshToken(Claims claims) {
        return TOKEN_TYPE_REFRESH.equals(claims.get(CLAIM_TOKEN_TYPE, String.class));
    }

    public Long extractUserId(Claims claims) {
        Number uid = claims.get(CLAIM_USER_ID, Number.class);
        return uid != null ? uid.longValue() : null;
    }

    public record GeneratedToken(String token, String jti, Instant expiresAt) {}
}