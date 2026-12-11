package com.teachus.backend.service;

import com.teachus.backend.entity.Notice;
import com.teachus.backend.entity.Parent;
import com.teachus.backend.entity.Role;
import com.teachus.backend.entity.Student;
import com.teachus.backend.entity.StudentParentMapping;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.ParentRepository;
import com.teachus.backend.repository.StudentParentMappingRepository;
import com.teachus.backend.repository.StudentRepository;
import com.teachus.backend.security.TeachUsUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AcademicAccessService {

    private final StudentRepository studentRepository;
    private final ParentRepository parentRepository;
    private final StudentParentMappingRepository mappingRepository;

    @Transactional(readOnly = true)
    public Student resolveAuthorizedStudent(TeachUsUserDetails principal, String requestedStudentId) {
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, "Authentication required.");
        }
        if (principal.getRole() == Role.RoleName.STUDENT) {
            Student student = getActiveStudentByUserId(principal.getUserId());
            if (requestedStudentId != null && !requestedStudentId.isBlank()
                    && !requestedStudentId.trim().equals(student.getUser().getPublicId())) {
                throw new ApiException(
                        HttpStatus.FORBIDDEN,
                        ErrorCode.ROLE_FORBIDDEN,
                        "Students can only access their own academic data."
                );
            }
            return student;
        }
        if (principal.getRole() == Role.RoleName.PARENT) {
            Parent parent = getActiveParentByUserId(principal.getUserId());
            List<StudentParentMapping> mappings = getAuthorizedWardMappings(parent);
            if (mappings.isEmpty()) {
                throw new ApiException(
                        HttpStatus.FORBIDDEN,
                        ErrorCode.ROLE_FORBIDDEN,
                        "No active student ward is linked to this parent account."
                );
            }
            if (requestedStudentId == null || requestedStudentId.isBlank()) {
                return mappings.get(0).getStudent();
            }
            String trimmedId = requestedStudentId.trim();
            return mappings.stream()
                    .map(StudentParentMapping::getStudent)
                    .filter(s -> s.getUser().getPublicId().equals(trimmedId))
                    .findFirst()
                    .orElseThrow(() -> new ApiException(
                            HttpStatus.FORBIDDEN,
                            ErrorCode.ROLE_FORBIDDEN,
                            "You are not authorized to access academic data for the requested ward."
                    ));
        }
        throw new ApiException(
                HttpStatus.FORBIDDEN,
                ErrorCode.ROLE_FORBIDDEN,
                "This endpoint is accessible only to Student and Parent accounts."
        );
    }

    @Transactional(readOnly = true)
    public Student resolveStudentOnly(TeachUsUserDetails principal) {
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, "Authentication required.");
        }
        if (principal.getRole() != Role.RoleName.STUDENT) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ROLE_FORBIDDEN,
                    "Only student accounts can perform this action."
            );
        }
        return getActiveStudentByUserId(principal.getUserId());
    }

    @Transactional(readOnly = true)
    public List<Student> resolveAuthorizedStudentsForPrincipal(TeachUsUserDetails principal) {
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, "Authentication required.");
        }
        if (principal.getRole() == Role.RoleName.STUDENT) {
            return List.of(getActiveStudentByUserId(principal.getUserId()));
        }
        if (principal.getRole() == Role.RoleName.PARENT) {
            Parent parent = getActiveParentByUserId(principal.getUserId());
            return getAuthorizedWardMappings(parent).stream()
                    .map(StudentParentMapping::getStudent)
                    .toList();
        }
        throw new ApiException(
                HttpStatus.FORBIDDEN,
                ErrorCode.ROLE_FORBIDDEN,
                "This endpoint is accessible only to Student and Parent accounts."
        );
    }

    public boolean isNoticeVisibleToStudent(Notice notice, Student student) {
        if (!notice.getCollege().getId().equals(student.getCollege().getId())) {
            return false;
        }
        if (notice.getDepartment() != null
                && !notice.getDepartment().getId().equals(student.getDepartment().getId())) {
            return false;
        }
        if (notice.getCourse() != null
                && !notice.getCourse().getId().equals(student.getCourse().getId())) {
            return false;
        }
        if (notice.getSemester() != null
                && !notice.getSemester().getId().equals(student.getSemester().getId())) {
            return false;
        }
        if (notice.getClassDivision() != null && !notice.getClassDivision().isBlank()) {
            String studentDiv = student.getClassDivision();
            return studentDiv != null && notice.getClassDivision().trim().equalsIgnoreCase(studentDiv.trim());
        }
        return true;
    }

    public boolean matchesSemesterFilter(com.teachus.backend.entity.Semester semester, String filter) {
        if (filter == null || filter.isBlank()) {
            return true;
        }
        String trimmed = filter.trim();
        return trimmed.equalsIgnoreCase(semester.getLabel())
                || trimmed.equals(String.valueOf(semester.getSemesterNumber()))
                || trimmed.equals(String.valueOf(semester.getId()));
    }

    private Student getActiveStudentByUserId(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Student profile not found."
                ));
        if (!student.getUser().isActive() || !student.getCollege().isActive()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_DEACTIVATED,
                    "This account or college is currently inactive."
            );
        }
        return student;
    }

    private Parent getActiveParentByUserId(Long userId) {
        Parent parent = parentRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Parent profile not found."
                ));
        if (!parent.getUser().isActive() || !parent.getCollege().isActive()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_DEACTIVATED,
                    "This account or college is currently inactive."
            );
        }
        return parent;
    }

    private List<StudentParentMapping> getAuthorizedWardMappings(Parent parent) {
        return mappingRepository.findByParentIdAndActiveTrueOrderByPrimaryContactDescIdAsc(parent.getId())
                .stream()
                .filter(m -> m.getStudent().getCollege().getId().equals(parent.getCollege().getId())
                        && m.getStudent().getCollege().isActive()
                        && m.getStudent().getUser().isActive())
                .toList();
    }
}
