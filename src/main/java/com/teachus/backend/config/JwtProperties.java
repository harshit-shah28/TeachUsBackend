package com.teachus.backend.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "teachus.jwt")
public class JwtProperties {

    private String secret;
    private String issuer = "teachus-backend";
    private long accessTokenExpirationSeconds = 900;
    private long refreshTokenExpirationSeconds = 604800;

    @PostConstruct
    void validate() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("teachus.jwt.secret (JWT_SECRET) must be configured and non-empty.");
        }
        byte[] keyBytes = resolveSecretBytes();
        if (keyBytes.length < 32) {
            throw new IllegalStateException("teachus.jwt.secret must be at least 256 bits (32 bytes) long.");
        }
    }

    public byte[] resolveSecretBytes() {
        try {
            byte[] decoded = Base64.getDecoder().decode(secret.trim());
            if (decoded.length >= 32) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }
}