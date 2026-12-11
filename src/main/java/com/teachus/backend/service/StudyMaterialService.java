package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.entity.Student;
import com.teachus.backend.entity.StudyMaterial;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.StudyMaterialRepository;
import com.teachus.backend.security.TeachUsUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class StudyMaterialService {

    private final AcademicAccessService accessService;
    private final StudyMaterialRepository studyMaterialRepository;
    private final AcademicFileStorageService fileStorageService;

    @Transactional(readOnly = true)
    public List<AcademicDtos.StudyMaterialDto> getStudyMaterials(
            TeachUsUserDetails principal,
            String studentId,
            String subjectId,
            String semester,
            String query
    ) {
        Student student = accessService.resolveAuthorizedStudent(principal, studentId);
        return getStudyMaterialsForStudent(student, subjectId, semester, query);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.StudyMaterialDto> getStudyMaterialsForStudent(
            Student student,
            String subjectId,
            String semester,
            String query
    ) {
        List<StudyMaterial> materials = studyMaterialRepository
                .findByCollegeIdAndCourseIdAndActiveTrueOrderByUploadedDateDescIdDesc(
                        student.getCollege().getId(),
                        student.getCourse().getId()
                );

        String normalizedQuery = query != null ? query.trim().toLowerCase(Locale.US) : "";

        return materials.stream()
                .filter(m -> subjectId == null || subjectId.isBlank()
                        || m.getSubject().getPublicId().equals(subjectId.trim()))
                .filter(m -> semester == null || semester.isBlank()
                        || "ALL".equalsIgnoreCase(semester.trim())
                        || accessService.matchesSemesterFilter(m.getSemester(), semester))
                .filter(m -> normalizedQuery.isEmpty()
                        || m.getTitle().toLowerCase(Locale.US).contains(normalizedQuery)
                        || (m.getDescription() != null && m.getDescription().toLowerCase(Locale.US).contains(normalizedQuery))
                        || m.getSubject().getName().toLowerCase(Locale.US).contains(normalizedQuery)
                        || m.getSubject().getCode().toLowerCase(Locale.US).contains(normalizedQuery)
                        || m.getFacultyName().toLowerCase(Locale.US).contains(normalizedQuery))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public MaterialDownload getAuthorizedMaterial(TeachUsUserDetails principal, String materialPublicId) {
        StudyMaterial material = studyMaterialRepository.findByPublicIdAndActiveTrue(materialPublicId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Study material was not found."
                ));

        List<Student> accessibleStudents = accessService.resolveAuthorizedStudentsForPrincipal(principal);
        boolean authorized = accessibleStudents.stream().anyMatch(s ->
                s.getCollege().getId().equals(material.getCollege().getId())
                        && s.getCourse().getId().equals(material.getCourse().getId()));
        if (!authorized) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ROLE_FORBIDDEN,
                    "You are not authorized to download this study material."
            );
        }

        Resource resource = fileStorageService.loadAsResource(material.getStorageKey());
        return new MaterialDownload(material.getFileName(), material.getFileType(), resource);
    }

    private AcademicDtos.StudyMaterialDto toDto(StudyMaterial m) {
        return new AcademicDtos.StudyMaterialDto(
                m.getPublicId(),
                m.getTitle(),
                m.getDescription(),
                m.getSubject().getPublicId(),
                m.getSubject().getName(),
                m.getSubject().getCode(),
                String.valueOf(m.getSemester().getSemesterNumber()),
                m.getFacultyName(),
                m.getUploadedDate().toString(),
                m.getFileName(),
                m.getFileType(),
                m.getFileSizeBytes(),
                "materials/" + m.getPublicId() + "/download"
        );
    }

    public record MaterialDownload(String fileName, String fileType, Resource resource) {}
}
