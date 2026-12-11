package com.teachus.backend.service;

import com.teachus.backend.dto.PortalDtos;
import com.teachus.backend.entity.Parent;
import com.teachus.backend.entity.Student;
import com.teachus.backend.entity.StudentParentMapping;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PortalMapper {

    public PortalDtos.WardSummaryDto toWardSummary(Student student) {
        double attPct = student.getAttendancePercentage().doubleValue();
        return toWardSummary(student, attPct, 0, 0, 0);
    }

    public PortalDtos.WardSummaryDto toWardSummary(
            Student student,
            double attendancePercentage,
            int todayLecturesCount,
            int unreadNoticesCount,
            int upcomingExamsCount
    ) {
        double minAttPct = student.getCollege().getMinAttendancePercentage().doubleValue();
        return new PortalDtos.WardSummaryDto(
                student.getUser().getPublicId(),
                student.getUser().getDisplayName(),
                student.getAvatarUrl(),
                student.getEnrollmentNumber(),
                student.getCollege().getName(),
                student.getCourse().getName(),
                student.getDepartment().getName(),
                student.getSemester().getLabel(),
                student.getClassDivision(),
                student.getAcademicYear().getLabel(),
                attendancePercentage,
                minAttPct,
                attendancePercentage < minAttPct,
                todayLecturesCount,
                unreadNoticesCount,
                upcomingExamsCount
        );
    }

    public PortalDtos.StudentProfileDto toStudentProfile(Student student, boolean canEdit) {
        return new PortalDtos.StudentProfileDto(
                student.getUser().getPublicId(),
                student.getUser().getDisplayName(),
                student.getAvatarUrl(),
                student.getEnrollmentNumber(),
                student.getRollNumber(),
                student.getCollege().getName(),
                student.getCourse().getName(),
                student.getDepartment().getName(),
                student.getSemester().getLabel(),
                student.getClassDivision(),
                student.getAcademicYear().getLabel(),
                student.getUser().getEmail(),
                student.getUser().getPhone(),
                student.getAlternatePhone(),
                student.getAddress(),
                student.getDateOfBirth(),
                student.getBloodGroup(),
                student.getGuardianName(),
                student.getGuardianPhone(),
                student.getGuardianRelation(),
                student.getUser().isActive() ? "ACTIVE" : "DEACTIVATED",
                student.getUser().getUsername(),
                canEdit && student.isCanEditContactDetails()
        );
    }

    public PortalDtos.ParentProfileDto toParentProfile(Parent parent, List<StudentParentMapping> mappings) {
        List<PortalDtos.WardSummaryDto> wards = mappings.stream()
                .map(m -> toWardSummary(m.getStudent()))
                .toList();
        return toParentProfileWithWards(parent, wards);
    }

    public PortalDtos.ParentProfileDto toParentProfileWithWards(Parent parent, List<PortalDtos.WardSummaryDto> wards) {
        return new PortalDtos.ParentProfileDto(
                parent.getUser().getPublicId(),
                parent.getUser().getDisplayName(),
                parent.getUser().getEmail(),
                parent.getUser().getPhone(),
                parent.getRelationLabel(),
                parent.getOccupation(),
                parent.getAddress(),
                parent.getUser().isActive() ? "ACTIVE" : "DEACTIVATED",
                wards
        );
    }
}
