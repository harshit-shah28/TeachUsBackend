package com.teachus.backend.repository;

import com.teachus.backend.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByVerificationToken(String verificationToken);
    Optional<PasswordResetToken> findByResetToken(String resetToken);

    @Modifying
    @Query("UPDATE PasswordResetToken prt SET prt.usedAt = :now WHERE prt.user.id = :userId AND prt.usedAt IS NULL")
    int invalidateActiveTokensForUser(@Param("userId") Long userId, @Param("now") Instant now);
}