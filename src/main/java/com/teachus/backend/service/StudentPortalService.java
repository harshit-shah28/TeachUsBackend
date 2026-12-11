package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.dto.PortalDtos;
import com.teachus.backend.entity.Student;
import com.teachus.backend.entity.User;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.StudentRepository;
import com.teachus.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentPortalService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final PortalMapper portalMapper;
    private final AttendanceService attendanceService;
    private final TimetableService timetableService;
    private final NoticeService noticeService;
    private final StudyMaterialService studyMaterialService;
    private final ExamService examService;
    private final NotificationService notificationService;

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public PortalDtos.DashboardSummaryDto getDashboard(Long userId) {
        Student student = getStudentByUserId(userId);
        PortalDtos.StudentProfileDto profile = portalMapper.toStudentProfile(student, true);

        double attPct = attendanceService.getEffectiveAttendancePercentage(student);
        double minAttPct = student.getCollege().getMinAttendancePercentage().doubleValue();

        List<AcademicDtos.TimetableEntryDto> todayTimetable = timetableService.getTodayTimetableForStudent(student);
        List<AcademicDtos.AttendanceRecordDto> recentAttendance = attendanceService.getRecentAttendanceForStudent(student, 8);
        List<AcademicDtos.NoticeDto> allNotices = noticeService.getNoticesForStudent(userId, student, null, null, "DESC");
        List<AcademicDtos.StudyMaterialDto> latestMaterials = studyMaterialService
                .getStudyMaterialsForStudent(student, null, null, null)
                .stream()
                .limit(5)
                .toList();
        List<AcademicDtos.ExamDto> upcomingExams = examService.getExamsForStudent(student, "UPCOMING");
        List<AcademicDtos.NotificationDto> recentNotifications = notificationService.getRecentNotificationsForUser(userId, 5);

        int todayLecturesCount = (int) todayTimetable.stream()
                .filter(t -> !"CANCELLED".equalsIgnoreCase(t.status()))
                .count();
        int unreadNoticesCount = (int) allNotices.stream().filter(n -> !n.read()).count();
        int pendingExamConfirmations = (int) upcomingExams.stream()
                .filter(e -> e.requiresConfirmation() && !e.confirmedByStudent())
                .count();
        int pendingTasksCount = unreadNoticesCount + pendingExamConfirmations;

        AcademicDtos.ExamDto nextExam = upcomingExams.isEmpty() ? null : upcomingExams.get(0);
        String recentSummary = !recentNotifications.isEmpty()
                ? recentNotifications.get(0).title()
                : todayLecturesCount + " lecture(s) today • " + unreadNoticesCount + " unread notice(s)";

        return new PortalDtos.DashboardSummaryDto(
                profile,
                null,
                null,
                attPct,
                minAttPct,
                attPct < minAttPct,
                todayLecturesCount,
                pendingTasksCount,
                unreadNoticesCount,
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

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public PortalDtos.StudentProfileDto getProfile(Long userId) {
        Student student = getStudentByUserId(userId);
        return portalMapper.toStudentProfile(student, true);
    }

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public PortalDtos.StudentProfileDto updateProfile(Long userId, PortalDtos.UpdateProfileRequest request) {
        Student student = getStudentByUserId(userId);
        if (!student.isCanEditContactDetails()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ROLE_FORBIDDEN,
                    "Contact profile editing is disabled by your college administrator."
            );
        }
        User user = student.getUser();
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
        if (request.alternatePhone() != null) {
            String trimmedAlt = request.alternatePhone().trim();
            student.setAlternatePhone(trimmedAlt.isEmpty() ? null : trimmedAlt);
        }
        if (request.address() != null && !request.address().isBlank()) {
            student.setAddress(request.address().trim());
        }
        userRepository.save(user);
        studentRepository.save(student);
        return portalMapper.toStudentProfile(student, true);
    }

    private Student getStudentByUserId(Long userId) {
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Student profile not found for this account."
                ));
    }
}
