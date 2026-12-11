package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.PortalDtos;
import com.teachus.backend.entity.Parent;
import com.teachus.backend.entity.Student;
import com.teachus.backend.entity.StudentParentMapping;
import com.teachus.backend.entity.User;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.ParentRepository;
import com.teachus.backend.repository.StudentParentMappingRepository;
import com.teachus.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ParentPortalService {

    private final ParentRepository parentRepository;
    private final StudentParentMappingRepository mappingRepository;
    private final UserRepository userRepository;
    private final PortalMapper portalMapper;
    private final AttendanceService attendanceService;
    private final TimetableService timetableService;
    private final NoticeService noticeService;
    private final StudyMaterialService studyMaterialService;
    private final ExamService examService;
    private final NotificationService notificationService;

    @PreAuthorize("hasRole('PARENT')")
    @Transactional(readOnly = true)
    public PortalDtos.DashboardSummaryDto getDashboard(Long parentUserId, String wardId) {
        Parent parent = getParentByUserId(parentUserId);
        List<StudentParentMapping> mappings = getAuthorizedMappings(parent);
        List<PortalDtos.WardSummaryDto> enrichedWards = mappings.stream()
                .map(m -> buildEnrichedWardSummary(parentUserId, m.getStudent()))
                .toList();
        PortalDtos.ParentProfileDto parentProfile = portalMapper.toParentProfileWithWards(parent, enrichedWards);

        StudentParentMapping activeMapping = resolveWardMapping(parent, mappings, wardId);
        if (activeMapping == null) {
            double minAttPct = parent.getCollege().getMinAttendancePercentage().doubleValue();
            return new PortalDtos.DashboardSummaryDto(
                    null,
                    parentProfile,
                    null,
                    0.0,
                    minAttPct,
                    false,
                    0,
                    0,
                    0,
                    null,
                    null,
                    "No linked active ward found.",
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    notificationService.getRecentNotificationsForUser(parentUserId, 5)
            );
        }

        Student wardStudent = activeMapping.getStudent();
        PortalDtos.WardSummaryDto activeWard = enrichedWards.stream()
                .filter(w -> w.studentId().equals(wardStudent.getUser().getPublicId()))
                .findFirst()
                .orElseGet(() -> buildEnrichedWardSummary(parentUserId, wardStudent));
        PortalDtos.StudentProfileDto wardStudentProfile = portalMapper.toStudentProfile(wardStudent, false);

        List<AcademicDtos.TimetableEntryDto> todayTimetable = timetableService.getTodayTimetableForStudent(wardStudent);
        List<AcademicDtos.AttendanceRecordDto> recentAttendance = attendanceService.getRecentAttendanceForStudent(wardStudent, 8);
        List<AcademicDtos.NoticeDto> allNotices = noticeService.getNoticesForStudent(parentUserId, wardStudent, null, null, "DESC");
        List<AcademicDtos.StudyMaterialDto> latestMaterials = studyMaterialService
                .getStudyMaterialsForStudent(wardStudent, null, null, null)
                .stream()
                .limit(5)
                .toList();
        List<AcademicDtos.ExamDto> upcomingExams = examService.getExamsForStudent(wardStudent, "UPCOMING");
        List<AcademicDtos.NotificationDto> recentNotifications = notificationService.getRecentNotificationsForUser(parentUserId, 5);

        int pendingExamConfirmations = (int) upcomingExams.stream()
                .filter(e -> e.requiresConfirmation() && !e.confirmedByStudent())
                .count();
        int pendingTasksCount = activeWard.unreadNoticesCount() + pendingExamConfirmations;

        AcademicDtos.ExamDto nextExam = upcomingExams.isEmpty() ? null : upcomingExams.get(0);
        String recentSummary = !recentNotifications.isEmpty()
                ? recentNotifications.get(0).title()
                : activeWard.todayLecturesCount() + " lecture(s) today • " + activeWard.unreadNoticesCount() + " unread notice(s)";

        return new PortalDtos.DashboardSummaryDto(
                wardStudentProfile,
                parentProfile,
                activeWard,
                activeWard.attendancePercentage(),
                activeWard.minimumAttendancePercentage(),
                activeWard.attendanceShortage(),
                activeWard.todayLecturesCount(),
                pendingTasksCount,
                activeWard.unreadNoticesCount(),
                nextExam != null ? nextExam.title() : null,
                nextExam != null ? nextExam.examDate() : null,
                recentSummary,
                todayTimetable,
                recentAttendance,
                allNotices.stream().limit(5).toList(),
                latestMaterials,
                upcomingExams.stream().limit(5).toList(),
                recentNotifications
        );
    }

    @PreAuthorize("hasRole('PARENT')")
    @Transactional(readOnly = true)
    public PortalDtos.ParentProfileDto getProfile(Long parentUserId) {
        Parent parent = getParentByUserId(parentUserId);
        List<StudentParentMapping> mappings = getAuthorizedMappings(parent);
        List<PortalDtos.WardSummaryDto> enrichedWards = mappings.stream()
                .map(m -> buildEnrichedWardSummary(parentUserId, m.getStudent()))
                .toList();
        return portalMapper.toParentProfileWithWards(parent, enrichedWards);
    }

    @PreAuthorize("hasRole('PARENT')")
    @Transactional
    public PortalDtos.ParentProfileDto updateProfile(Long parentUserId, PortalDtos.UpdateProfileRequest request) {
        Parent parent = getParentByUserId(parentUserId);
        User user = parent.getUser();
        if (request.email() != null && !request.email().isBlank()) {
            String normalizedEmail = request.email().trim();
            if (userRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, user.getId())) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        ErrorCode.DUPLICATE_RESOURCE,
                        "That email address is already linked to another account."
                );
            }
            user.setEmail(normalizedEmail);
        }
        if (request.phone() != null && !request.phone().isBlank()) {
            user.setPhone(request.phone().trim());
        }
        if (request.address() != null && !request.address().isBlank()) {
            parent.setAddress(request.address().trim());
        }
        userRepository.save(user);
        parentRepository.save(parent);
        List<StudentParentMapping> mappings = getAuthorizedMappings(parent);
        List<PortalDtos.WardSummaryDto> enrichedWards = mappings.stream()
                .map(m -> buildEnrichedWardSummary(parentUserId, m.getStudent()))
                .toList();
        return portalMapper.toParentProfileWithWards(parent, enrichedWards);
    }

    @PreAuthorize("hasRole('PARENT')")
    @Transactional(readOnly = true)
    public List<PortalDtos.WardSummaryDto> getLinkedWards(Long parentUserId) {
        Parent parent = getParentByUserId(parentUserId);
        return getAuthorizedMappings(parent)
                .stream()
                .map(m -> buildEnrichedWardSummary(parentUserId, m.getStudent()))
                .toList();
    }

    @PreAuthorize("hasRole('PARENT')")
    @Transactional(readOnly = true)
    public PortalDtos.StudentProfileDto getWardProfile(Long parentUserId, String wardId) {
        Parent parent = getParentByUserId(parentUserId);
        StudentParentMapping mapping = mappingRepository
                .findByParentIdAndStudentUserPublicIdAndActiveTrue(parent.getId(), wardId)
                .filter(m -> isMappingAccessible(parent, m))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN,
                        ErrorCode.ROLE_FORBIDDEN,
                        "You are not authorized to view this student's profile."
                ));
        return portalMapper.toStudentProfile(mapping.getStudent(), false);
    }

    private PortalDtos.WardSummaryDto buildEnrichedWardSummary(Long parentUserId, Student student) {
        double attPct = attendanceService.getEffectiveAttendancePercentage(student);
        int todayLectures = (int) timetableService.getTodayTimetableForStudent(student).stream()
                .filter(t -> !"CANCELLED".equalsIgnoreCase(t.status()))
                .count();
        int unreadNotices = (int) noticeService.getNoticesForStudent(parentUserId, student, null, null, "DESC")
                .stream()
                .filter(n -> !n.read())
                .count();
        int upcomingExams = examService.getExamsForStudent(student, "UPCOMING").size();
        return portalMapper.toWardSummary(student, attPct, todayLectures, unreadNotices, upcomingExams);
    }

    private StudentParentMapping resolveWardMapping(Parent parent, List<StudentParentMapping> mappings, String wardId) {
        if (wardId == null || wardId.isBlank()) {
            return mappings.isEmpty() ? null : mappings.get(0);
        }
        return mappingRepository.findByParentIdAndStudentUserPublicIdAndActiveTrue(parent.getId(), wardId.trim())
                .filter(m -> isMappingAccessible(parent, m))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN,
                        ErrorCode.ROLE_FORBIDDEN,
                        "You are not authorized to access data for the requested ward."
                ));
    }

    private List<StudentParentMapping> getAuthorizedMappings(Parent parent) {
        return mappingRepository.findByParentIdAndActiveTrueOrderByPrimaryContactDescIdAsc(parent.getId())
                .stream()
                .filter(m -> isMappingAccessible(parent, m))
                .toList();
    }

    private boolean isMappingAccessible(Parent parent, StudentParentMapping mapping) {
        return mapping.getStudent().getCollege().getId().equals(parent.getCollege().getId())
                && mapping.getStudent().getCollege().isActive()
                && mapping.getStudent().getUser().isActive();
    }

    private Parent getParentByUserId(Long userId) {
        return parentRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Parent profile not found for this account."
                ));
    }
}
