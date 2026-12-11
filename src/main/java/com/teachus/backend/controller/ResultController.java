package com.teachus.backend.controller;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.ResultService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/results")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('STUDENT', 'PARENT')")
@Tag(name = "Results", description = "Subject-wise and semester-wise examination results")
public class ResultController {

    private final ResultService resultService;

    @Operation(summary = "Get semester-wise and subject-wise examination results")
    @GetMapping
    public ResponseEntity<ApiResponse<AcademicDtos.StudentResultsDto>> getResults(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String academicYear
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Examination results loaded.",
                resultService.getResults(userDetails, studentId, semester, academicYear)
        ));
    }

    @Operation(summary = "Get examination result details for a specific semester")
    @GetMapping("/semesters/{semesterId}")
    public ResponseEntity<ApiResponse<AcademicDtos.SemesterResultDto>> getSemesterResult(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @PathVariable String semesterId,
            @RequestParam(required = false) String studentId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Semester result loaded.",
                resultService.getSemesterResult(userDetails, semesterId, studentId)
        ));
    }
}
