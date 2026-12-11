package com.teachus.backend.controller;

import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.security.TeachUsUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Faculty & Admin RBAC", description = "Role-protected endpoints verifying FACULTY and ADMIN authorization rules")
public class PortalAccessController {

    @Operation(summary = "Faculty portal access check (FACULTY or ADMIN)")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    @GetMapping("/faculty/status")
    public ResponseEntity<ApiResponse<Map<String, String>>> facultyStatus(
            @AuthenticationPrincipal TeachUsUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Faculty access verified.", Map.of(
                "userId", userDetails.getPublicId(),
                "role", userDetails.getRole().name()
        )));
    }

    @Operation(summary = "Admin portal access check (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/status")
    public ResponseEntity<ApiResponse<Map<String, String>>> adminStatus(
            @AuthenticationPrincipal TeachUsUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Admin access verified.", Map.of(
                "userId", userDetails.getPublicId(),
                "role", userDetails.getRole().name()
        )));
    }
}