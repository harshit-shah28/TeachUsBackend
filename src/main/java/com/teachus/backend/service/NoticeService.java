package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.entity.Notice;
import com.teachus.backend.entity.NoticeRead;
import com.teachus.backend.entity.Student;
import com.teachus.backend.entity.User;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.NoticeReadRepository;
import com.teachus.backend.repository.NoticeRepository;
import com.teachus.backend.repository.UserRepository;
import com.teachus.backend.security.TeachUsUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private final AcademicAccessService accessService;
    private final NoticeRepository noticeRepository;
    private final NoticeReadRepository noticeReadRepository;
    private final UserRepository userRepository;
    private final AcademicFileStorageService fileStorageService;

    @Transactional(readOnly = true)
    public List<AcademicDtos.NoticeDto> getNotices(
            TeachUsUserDetails principal,
            String studentId,
            String category,
            String query,
            String sortOrder
    ) {
        Student student = accessService.resolveAuthorizedStudent(principal, studentId);
        return getNoticesForStudent(principal.getUserId(), student, category, query, sortOrder);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.NoticeDto> getNoticesForStudent(
            Long readerUserId,
            Student student,
            String category,
            String query,
            String sortOrder
    ) {
        List<Notice> notices = noticeRepository.findByCollegeIdOrderByPublishedAtDesc(student.getCollege().getId());
        Set<Long> readIds = noticeReadRepository.findByUserId(readerUserId).stream()
                .map(nr -> nr.getNotice().getId())
                .collect(Collectors.toSet());

        String normalizedQuery = query != null ? query.trim().toLowerCase(Locale.US) : "";
        Comparator<Notice> comparator = "ASC".equalsIgnoreCase(sortOrder)
                ? Comparator.comparing(Notice::getPublishedAt)
                : Comparator.comparing(Notice::getPublishedAt).reversed();

        return notices.stream()
                .filter(n -> accessService.isNoticeVisibleToStudent(n, student))
                .filter(n -> category == null || category.isBlank()
                        || "ALL".equalsIgnoreCase(category.trim())
                        || n.getCategory().equalsIgnoreCase(category.trim()))
                .filter(n -> normalizedQuery.isEmpty()
                        || n.getTitle().toLowerCase(Locale.US).contains(normalizedQuery)
                        || n.getDescription().toLowerCase(Locale.US).contains(normalizedQuery)
                        || n.getPublishingAuthority().toLowerCase(Locale.US).contains(normalizedQuery))
                .sorted(comparator)
                .map(n -> toDto(n, readIds.contains(n.getId())))
                .toList();
    }

    @Transactional
    public void markNoticeRead(TeachUsUserDetails principal, String noticePublicId) {
        Notice notice = noticeRepository.findByPublicId(noticePublicId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Notice was not found."
                ));
        verifyAuthorizedToViewNotice(principal, notice);

        if (!noticeReadRepository.existsByNoticeIdAndUserId(notice.getId(), principal.getUserId())) {
            User user = userRepository.getReferenceById(principal.getUserId());
            NoticeRead nr = new NoticeRead();
            nr.setNotice(notice);
            nr.setUser(user);
            nr.setReadAt(Instant.now());
            noticeReadRepository.save(nr);
        }
    }

    @Transactional(readOnly = true)
    public NoticeAttachmentDownload getAuthorizedAttachment(TeachUsUserDetails principal, String noticePublicId) {
        Notice notice = noticeRepository.findByPublicId(noticePublicId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Notice was not found."
                ));
        verifyAuthorizedToViewNotice(principal, notice);

        if (notice.getAttachmentStorageKey() == null || notice.getAttachmentStorageKey().isBlank()) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    ErrorCode.RESOURCE_NOT_FOUND,
                    "This notice does not have an attachment."
            );
        }
        Resource resource = fileStorageService.loadAsResource(notice.getAttachmentStorageKey());
        String filename = notice.getAttachmentName() != null ? notice.getAttachmentName() : "notice-attachment.pdf";
        String type = notice.getAttachmentType() != null ? notice.getAttachmentType() : "PDF";
        return new NoticeAttachmentDownload(filename, type, resource);
    }

    private void verifyAuthorizedToViewNotice(TeachUsUserDetails principal, Notice notice) {
        List<Student> accessibleStudents = accessService.resolveAuthorizedStudentsForPrincipal(principal);
        boolean visible = accessibleStudents.stream()
                .anyMatch(s -> accessService.isNoticeVisibleToStudent(notice, s));
        if (!visible) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ROLE_FORBIDDEN,
                    "You are not authorized to access this notice."
            );
        }
    }

    private AcademicDtos.NoticeDto toDto(Notice n, boolean read) {
        boolean hasAttachment = n.getAttachmentStorageKey() != null && !n.getAttachmentStorageKey().isBlank();
        String endpoint = hasAttachment ? "notices/" + n.getPublicId() + "/attachment" : null;
        return new AcademicDtos.NoticeDto(
                n.getPublicId(),
                n.getTitle(),
                n.getDescription(),
                n.getCategory(),
                n.getPublishingAuthority(),
                n.getPublishedAt().toString(),
                read,
                hasAttachment,
                n.getAttachmentName(),
                n.getAttachmentType(),
                n.getAttachmentSizeBytes(),
                endpoint
        );
    }

    public record NoticeAttachmentDownload(String fileName, String fileType, Resource resource) {}
}
