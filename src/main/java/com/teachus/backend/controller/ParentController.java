package com.teachus.backend.controller;

import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.dto.PortalDtos;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.ParentPortalService;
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
@RequestMapping("/api/v1/parent")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Parent Portal", description = "Endpoints restricted to PARENT role with strict ward ownership isolation")
public class ParentController {

    private final ParentPortalService parentPortalService;

    @Operation(summary = "Get parent dashboard for selected linked ward")
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<PortalDtos.DashboardSummaryDto>> getDashboard(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestParam(value = "wardId", required = false) String wardId
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Parent dashboard loaded.", parentPortalService.getDashboard(userDetails.getUserId(), wardId)));
    }

    @Operation(summary = "Get authenticated parent profile and linked wards")
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<PortalDtos.ParentProfileDto>> getProfile(
            @AuthenticationPrincipal TeachUsUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Parent profile loaded.", parentPortalService.getProfile(userDetails.getUserId())));
    }

    @Operation(summary = "Update authenticated parent contact details")
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<PortalDtos.ParentProfileDto>> updateProfile(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @Valid @RequestBody PortalDtos.UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Parent profile updated.", parentPortalService.updateProfile(userDetails.getUserId(), request)));
    }

    @Operation(summary = "List wards linked to authenticated parent")
    @GetMapping("/wards")
    public ResponseEntity<ApiResponse<List<PortalDtos.WardSummaryDto>>> getLinkedWards(
            @AuthenticationPrincipal TeachUsUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Linked wards loaded.", parentPortalService.getLinkedWards(userDetails.getUserId())));
    }

    @Operation(summary = "Get student profile for a linked ward (403 if not linked)")
    @GetMapping("/wards/{wardId}/profile")
    public ResponseEntity<ApiResponse<PortalDtos.StudentProfileDto>> getWardProfile(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @PathVariable String wardId
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Ward profile loaded.", parentPortalService.getWardProfile(userDetails.getUserId(), wardId)));
    }
}