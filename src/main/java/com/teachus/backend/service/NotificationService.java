package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.entity.Notification;
import com.teachus.backend.entity.User;
import com.teachus.backend.entity.UserFcmToken;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.NotificationRepository;
import com.teachus.backend.repository.UserFcmTokenRepository;
import com.teachus.backend.security.TeachUsUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserFcmTokenRepository fcmTokenRepository;
    private final FcmPushGateway fcmPushGateway;

    @Transactional(readOnly = true)
    public List<AcademicDtos.NotificationDto> getNotifications(TeachUsUserDetails principal) {
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, "Authentication required.");
        }
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDescIdDesc(principal.getUserId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.NotificationDto> getRecentNotificationsForUser(Long userId, int limit) {
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDescIdDesc(userId)
                .stream()
                .limit(limit)
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public void markNotificationRead(TeachUsUserDetails principal, String notificationPublicId) {
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, "Authentication required.");
        }
        Notification notification = notificationRepository.findByPublicId(notificationPublicId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Notification was not found."
                ));

        if (!notification.getRecipientUser().getId().equals(principal.getUserId())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ROLE_FORBIDDEN,
                    "You are not authorized to modify this notification."
            );
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public Notification createAndDispatch(
            User recipient,
            String title,
            String message,
            String type,
            String targetScreen,
            String targetId
    ) {
        Notification notification = new Notification();
        notification.setPublicId("NTF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        notification.setCollege(recipient.getCollege());
        notification.setRecipientUser(recipient);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setRead(false);
        notification.setTargetScreen(targetScreen);
        notification.setTargetId(targetId);

        List<UserFcmToken> tokens = fcmTokenRepository.findByUserIdAndActiveTrue(recipient.getId());
        boolean anySent = false;
        if (!tokens.isEmpty()) {
            Map<String, String> data = new LinkedHashMap<>();
            data.put("notificationId", notification.getPublicId());
            data.put("type", type);
            if (targetScreen != null) {
                data.put("targetScreen", targetScreen);
            }
            if (targetId != null) {
                data.put("targetId", targetId);
            }
            for (UserFcmToken token : tokens) {
                if (fcmPushGateway.sendPush(token.getFcmToken(), title, message, data)) {
                    anySent = true;
                }
            }
        }
        notification.setFcmDispatched(anySent);
        return notificationRepository.save(notification);
    }

    public AcademicDtos.NotificationDto toDto(Notification n) {
        return new AcademicDtos.NotificationDto(
                n.getPublicId(),
                n.getTitle(),
                n.getMessage(),
                n.getType(),
                n.getCreatedAt().toString(),
                n.isRead(),
                n.getTargetScreen(),
                n.getTargetId()
        );
    }
}
