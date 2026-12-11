package com.teachus.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class PortalDtos {

    private PortalDtos() {
    }

    @Schema(description = "Ward summary associated with a parent account")
    public record WardSummaryDto(
        String studentId,
        String fullName,
        String avatarUrl,
        String enrollmentNumber,
        String collegeName,
        String course,
        String department,
        String semester,
        String classDivision,
        String academicYear,
        double attendancePercentage,
        double minimumAttendancePercentage,
        boolean attendanceShortage,
        int todayLecturesCount,
        int unreadNoticesCount,
        int upcomingExamsCount
    ) {}

    @Schema(description = "Student academic and contact profile")
    public record StudentProfileDto(
        String id,
        String fullName,
        String avatarUrl,
        String enrollmentNumber,
        String rollNumber,
        String collegeName,
        String course,
        String department,
        String semester,
        String classDivision,
        String academicYear,
        String email,
        String phone,
        String alternatePhone,
        String address,
        String dateOfBirth,
        String bloodGroup,
        String guardianName,
        String guardianPhone,
        String guardianRelation,
        String accountStatus,
        String username,
        boolean canEditContactDetails
    ) {}

    @Schema(description = "Parent profile with linked wards")
    public record ParentProfileDto(
        String id,
        String fullName,
        String email,
        String phone,
        String relation,
        String occupation,
        String address,
        String accountStatus,
        List<WardSummaryDto> wards
    ) {}

    @Schema(description = "Student or Parent dashboard payload")
    public record DashboardSummaryDto(
        StudentProfileDto studentProfile,
        ParentProfileDto parentProfile,
        WardSummaryDto activeWard,
        double overallAttendancePercentage,
        double minimumAttendancePercentage,
        boolean attendanceShortage,
        int todayLecturesCount,
        int pendingTasksCount,
        int unreadNoticesCount,
        String upcomingExamTitle,
        String upcomingExamDate,
        String recentUpdateSummary,
        List<AcademicDtos.TimetableEntryDto> todayTimetable,
        List<AcademicDtos.AttendanceRecordDto> recentAttendance,
        List<AcademicDtos.NoticeDto> recentNotices,
        List<AcademicDtos.StudyMaterialDto> latestMaterials,
        List<AcademicDtos.ExamDto> upcomingExams,
        List<AcademicDtos.NotificationDto> recentNotifications
    ) {}

    @Schema(description = "Editable contact details update request")
    public record UpdateProfileRequest(
        @Pattern(regexp = "^$|^[0-9+\\-()\\s]{7,32}$", message = "Phone number must contain 7 to 32 valid phone characters.")
        @Size(max = 32, message = "Phone number must not exceed 32 characters.")
        String phone,
        @Pattern(regexp = "^$|^[0-9+\\-()\\s]{7,32}$", message = "Alternate phone number must contain 7 to 32 valid phone characters.")
        @Size(max = 32, message = "Alternate phone number must not exceed 32 characters.")
        String alternatePhone,
        @Email(message = "Enter a valid email address.")
        @Size(max = 180, message = "Email must not exceed 180 characters.")
        String email,
        @Size(max = 500, message = "Address must not exceed 500 characters.")
        String address
    ) {}
}
