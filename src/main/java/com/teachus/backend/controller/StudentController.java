package com.teachus.backend.controller;

import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.dto.PortalDtos;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.StudentPortalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/student")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Student Portal", description = "Endpoints restricted to STUDENT role")
public class StudentController {

    private final StudentPortalService studentPortalService;

    @Operation(summary = "Get authenticated student dashboard summary")
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<PortalDtos.DashboardSummaryDto>> getDashboard(
            @AuthenticationPrincipal TeachUsUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Student dashboard loaded.", studentPortalService.getDashboard(userDetails.getUserId())));
    }

    @Operation(summary = "Get authenticated student profile")
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<PortalDtos.StudentProfileDto>> getProfile(
            @AuthenticationPrincipal TeachUsUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Student profile loaded.", studentPortalService.getProfile(userDetails.getUserId())));
    }

    @Operation(summary = "Update editable student contact details")
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<PortalDtos.StudentProfileDto>> updateProfile(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @Valid @RequestBody PortalDtos.UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Student profile updated.", studentPortalService.updateProfile(userDetails.getUserId(), request)));
    }
}