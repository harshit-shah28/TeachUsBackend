package com.teachus.backend.controller;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exams")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('STUDENT', 'PARENT')")
@Tag(name = "Examinations", description = "Examination schedules, seating details, and student confirmation")
public class ExamController {

    private final ExamService examService;

    @Operation(summary = "List upcoming, ongoing, or completed examinations")
    @GetMapping
    public ResponseEntity<ApiResponse<List<AcademicDtos.ExamDto>>> getExams(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Examinations loaded.",
                examService.getExams(userDetails, studentId, status)
        ));
    }

    @Operation(summary = "Confirm examination attendance/registration (STUDENT role only)")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/{examId}/confirm")
    public ResponseEntity<ApiResponse<AcademicDtos.ExamDto>> confirmExam(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @PathVariable String examId,
            @RequestBody(required = false) AcademicDtos.ExamConfirmRequest request
    ) {
        boolean confirmed = request == null || request.confirmed();
        return ResponseEntity.ok(ApiResponse.ok(
                confirmed ? "Examination confirmed." : "Examination confirmation updated.",
                examService.confirmExam(userDetails, examId, confirmed)
        ));
    }
}
