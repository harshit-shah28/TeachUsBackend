package com.teachus.backend.controller;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.AttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('STUDENT', 'PARENT')")
@Tag(name = "Attendance", description = "Student and linked-ward attendance overview, analytics, and history")
public class AttendanceController {

    private final AttendanceService attendanceService;

    @Operation(summary = "Get attendance overview with subject breakdown, monthly trend, policy, and shortage alerts")
    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<AcademicDtos.AttendanceOverviewDto>> getOverview(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String semester
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Attendance overview loaded.",
                attendanceService.getAttendanceOverview(userDetails, studentId, academicYear, semester)
        ));
    }

    @Operation(summary = "Get lecture-by-lecture attendance history with optional filters")
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<AcademicDtos.AttendanceRecordDto>>> getHistory(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String subjectId,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Attendance history loaded.",
                attendanceService.getAttendanceHistory(userDetails, studentId, subjectId, month, year)
        ));
    }
}
