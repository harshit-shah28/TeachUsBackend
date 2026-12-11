package com.teachus.backend.repository;

import com.teachus.backend.entity.UserFcmToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserFcmTokenRepository extends JpaRepository<UserFcmToken, Long> {
    Optional<UserFcmToken> findByUserIdAndFcmToken(Long userId, String fcmToken);

    List<UserFcmToken> findByUserIdAndActiveTrue(Long userId);
}
