package com.teachus.backend.controller;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.TimetableService;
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
@RequestMapping("/api/v1/timetable")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('STUDENT', 'PARENT')")
@Tag(name = "Timetable", description = "Daily and weekly class schedule for students and linked wards")
public class TimetableController {

    private final TimetableService timetableService;

    @Operation(summary = "Get timetable slots for a date or week")
    @GetMapping
    public ResponseEntity<ApiResponse<List<AcademicDtos.TimetableEntryDto>>> getTimetable(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) Integer weekOffset,
            @RequestParam(required = false) String subjectId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Timetable loaded.",
                timetableService.getTimetable(userDetails, studentId, date, weekOffset, subjectId)
        ));
    }
}
