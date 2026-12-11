package com.teachus.backend.controller;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.StudyMaterialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/materials")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('STUDENT', 'PARENT')")
@Tag(name = "Study Materials", description = "Course notes, syllabus, question banks, and authorized file download")
public class StudyMaterialController {

    private final StudyMaterialService studyMaterialService;

    @Operation(summary = "List course study materials filtered by subject, semester, or search query")
    @GetMapping
    public ResponseEntity<ApiResponse<List<AcademicDtos.StudyMaterialDto>>> getStudyMaterials(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String subjectId,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String query
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Study materials loaded.",
                studyMaterialService.getStudyMaterials(userDetails, studentId, subjectId, semester, query)
        ));
    }

    @Operation(summary = "Download authorized study material document")
    @GetMapping("/{materialId}/download")
    public ResponseEntity<Resource> downloadMaterial(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @PathVariable String materialId
    ) {
        StudyMaterialService.MaterialDownload download = studyMaterialService.getAuthorizedMaterial(userDetails, materialId);
        return ResponseEntity.ok()
                .contentType(resolveMediaType(download.fileType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(download.fileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(download.resource());
    }

    private MediaType resolveMediaType(String fileType) {
        if (fileType == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        return switch (fileType.trim().toUpperCase(Locale.US)) {
            case "PDF" -> MediaType.APPLICATION_PDF;
            case "PNG" -> MediaType.IMAGE_PNG;
            case "JPG", "JPEG" -> MediaType.IMAGE_JPEG;
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }
}
