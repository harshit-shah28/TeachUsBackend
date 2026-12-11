package com.teachus.backend.repository;

import com.teachus.backend.entity.LoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {
    Optional<LoginAttempt> findByIdentifierAndIpAddress(String identifier, String ipAddress);
}