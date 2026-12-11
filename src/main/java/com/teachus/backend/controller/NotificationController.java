package com.teachus.backend.controller;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.dto.AuthDtos;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.AuthService;
import com.teachus.backend.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Notifications", description = "In-app notification inbox and device FCM push token registration")
public class NotificationController {

    private final AuthService authService;
    private final NotificationService notificationService;

    @Operation(summary = "List notifications for the authenticated user")
    @GetMapping
    public ResponseEntity<ApiResponse<List<AcademicDtos.NotificationDto>>> getNotifications(
            @AuthenticationPrincipal TeachUsUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Notifications loaded.",
                notificationService.getNotifications(userDetails)
        ));
    }

    @Operation(summary = "Mark a specific notification as read")
    @PostMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<Void>> markNotificationRead(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @PathVariable String notificationId
    ) {
        notificationService.markNotificationRead(userDetails, notificationId);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read."));
    }

    @Operation(summary = "Register or refresh device FCM token for authenticated user")
    @PostMapping("/fcm-token")
    public ResponseEntity<ApiResponse<Void>> registerFcmToken(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @Valid @RequestBody AuthDtos.FcmTokenRequest request
    ) {
        authService.registerFcmToken(userDetails, request);
        return ResponseEntity.ok(ApiResponse.ok("FCM token registered."));
    }
}
