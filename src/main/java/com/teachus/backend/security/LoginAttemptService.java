package com.teachus.backend.security;

import com.teachus.backend.config.SecurityProperties;
import com.teachus.backend.entity.LoginAttempt;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.LoginAttemptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final LoginAttemptRepository loginAttemptRepository;
    private final SecurityProperties securityProperties;

    @Transactional(readOnly = true, noRollbackFor = ApiException.class)
    public void assertNotBlocked(String identifier, String ipAddress) {
        String key = normalize(identifier);
        loginAttemptRepository.findByIdentifierAndIpAddress(key, ipAddress)
                .ifPresent(attempt -> {
                    if (attempt.getLockedUntil() != null && Instant.now().isBefore(attempt.getLockedUntil())) {
                        throw new ApiException(
                                HttpStatus.TOO_MANY_REQUESTS,
                                ErrorCode.TOO_MANY_REQUESTS,
                                "Too many failed login attempts. Please try again later."
                        );
                    }
                });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String identifier, String ipAddress) {
        String key = normalize(identifier);
        Instant now = Instant.now();
        LoginAttempt attempt = loginAttemptRepository.findByIdentifierAndIpAddress(key, ipAddress)
                .orElseGet(() -> {
                    LoginAttempt created = new LoginAttempt();
                    created.setIdentifier(key);
                    created.setIpAddress(ipAddress);
                    return created;
                });

        if (attempt.getLockedUntil() != null && now.isAfter(attempt.getLockedUntil())) {
            attempt.setFailedCount(0);
            attempt.setLockedUntil(null);
        }

        int nextCount = attempt.getFailedCount() + 1;
        attempt.setFailedCount(nextCount);
        attempt.setLastFailedAt(now);

        int maxAttempts = Math.max(1, securityProperties.getBruteForce().getMaxAttempts());
        if (nextCount >= maxAttempts) {
            attempt.setLockedUntil(now.plus(securityProperties.getBruteForce().getLockMinutes(), ChronoUnit.MINUTES));
        }

        loginAttemptRepository.save(attempt);
    }

    @Transactional
    public void recordSuccess(String identifier, String ipAddress) {
        String key = normalize(identifier);
        loginAttemptRepository.findByIdentifierAndIpAddress(key, ipAddress)
                .ifPresent(attempt -> {
                    attempt.setFailedCount(0);
                    attempt.setLockedUntil(null);
                    loginAttemptRepository.save(attempt);
                });
    }

    private String normalize(String identifier) {
        return identifier == null ? "" : identifier.trim().toLowerCase();
    }
}