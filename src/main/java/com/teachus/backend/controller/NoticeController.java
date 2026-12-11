package com.teachus.backend.controller;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.ApiResponse;
import com.teachus.backend.security.TeachUsUserDetails;
import com.teachus.backend.service.NoticeService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/notices")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('STUDENT', 'PARENT')")
@Tag(name = "Notices", description = "College, department, and class notices with read tracking and attachments")
public class NoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "Get scoped notices filtered by category, search query, and sort order")
    @GetMapping
    public ResponseEntity<ApiResponse<List<AcademicDtos.NoticeDto>>> getNotices(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String sort
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Notices loaded.",
                noticeService.getNotices(userDetails, studentId, category, query, sort)
        ));
    }

    @Operation(summary = "Mark a notice as read for the authenticated user")
    @PostMapping("/{noticeId}/read")
    public ResponseEntity<ApiResponse<Void>> markNoticeRead(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @PathVariable String noticeId
    ) {
        noticeService.markNoticeRead(userDetails, noticeId);
        return ResponseEntity.ok(ApiResponse.ok("Notice marked as read."));
    }

    @Operation(summary = "Download authorized notice attachment")
    @GetMapping("/{noticeId}/attachment")
    public ResponseEntity<Resource> downloadAttachment(
            @AuthenticationPrincipal TeachUsUserDetails userDetails,
            @PathVariable String noticeId
    ) {
        NoticeService.NoticeAttachmentDownload download = noticeService.getAuthorizedAttachment(userDetails, noticeId);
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
