package com.teachus.backend.repository;

import com.teachus.backend.entity.Notification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientUserIdOrderByCreatedAtDescIdDesc(Long recipientUserId);

    @EntityGraph(attributePaths = {"recipientUser", "college"})
    Optional<Notification> findByPublicId(String publicId);

    long countByRecipientUserIdAndReadFalse(Long recipientUserId);
}
