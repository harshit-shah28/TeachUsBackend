package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.entity.Student;
import com.teachus.backend.entity.TimetableSlot;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.TimetableSlotRepository;
import com.teachus.backend.security.TeachUsUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TimetableService {

    private final AcademicAccessService accessService;
    private final TimetableSlotRepository timetableSlotRepository;

    @Transactional(readOnly = true)
    public List<AcademicDtos.TimetableEntryDto> getTimetable(
            TeachUsUserDetails principal,
            String studentId,
            String dateStr,
            Integer weekOffset,
            String subjectId
    ) {
        Student student = accessService.resolveAuthorizedStudent(principal, studentId);
        return getTimetableForStudent(student, dateStr, weekOffset, subjectId);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.TimetableEntryDto> getTimetableForStudent(
            Student student,
            String dateStr,
            Integer weekOffset,
            String subjectId
    ) {
        ZoneId zoneId = resolveZone(student.getCollege().getTimezone());
        LocalDate requestedDate = parseOptionalDate(dateStr);
        LocalDate anchorDate = requestedDate != null
                ? requestedDate
                : LocalDate.now(zoneId).plusWeeks(weekOffset != null ? weekOffset : 0);
        LocalDate weekMonday = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekSunday = weekMonday.plusDays(6);

        List<TimetableSlot> slots = timetableSlotRepository.findByCollegeIdAndCourseIdAndSemesterIdOrderByStartTimeAsc(
                student.getCollege().getId(),
                student.getCourse().getId(),
                student.getSemester().getId()
        );

        return slots.stream()
                .filter(slot -> slot.getClassDivision() == null || slot.getClassDivision().isBlank()
                        || (student.getClassDivision() != null
                        && slot.getClassDivision().trim().equalsIgnoreCase(student.getClassDivision().trim())))
                .filter(slot -> subjectId == null || subjectId.isBlank()
                        || slot.getSubject().getPublicId().equals(subjectId.trim()))
                .map(slot -> {
                    LocalDate effectiveDate = resolveEffectiveDate(slot, weekMonday);
                    return new ResolvedSlot(slot, effectiveDate);
                })
                .filter(rs -> !rs.effectiveDate.isBefore(weekMonday) && !rs.effectiveDate.isAfter(weekSunday))
                .filter(rs -> requestedDate == null || rs.effectiveDate.equals(requestedDate))
                .sorted(Comparator
                        .comparing((ResolvedSlot rs) -> rs.effectiveDate)
                        .thenComparing(rs -> rs.slot.getStartTime()))
                .map(rs -> toDto(rs.slot, rs.effectiveDate))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.TimetableEntryDto> getTodayTimetableForStudent(Student student) {
        ZoneId zoneId = resolveZone(student.getCollege().getTimezone());
        String today = LocalDate.now(zoneId).toString();
        return getTimetableForStudent(student, today, 0, null);
    }

    private LocalDate resolveEffectiveDate(TimetableSlot slot, LocalDate weekMonday) {
        if (slot.getSlotDate() != null) {
            return slot.getSlotDate();
        }
        DayOfWeek dow = parseDayOfWeek(slot.getDayOfWeek());
        return weekMonday.with(TemporalAdjusters.nextOrSame(dow));
    }

    private DayOfWeek parseDayOfWeek(String raw) {
        if (raw == null || raw.isBlank()) {
            return DayOfWeek.MONDAY;
        }
        try {
            return DayOfWeek.valueOf(raw.trim().toUpperCase(Locale.US));
        } catch (IllegalArgumentException ex) {
            return DayOfWeek.MONDAY;
        }
    }

    private LocalDate parseOptionalDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr.trim());
        } catch (DateTimeParseException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST,
                    "Invalid date parameter. Expected yyyy-MM-dd.");
        }
    }

    private ZoneId resolveZone(String tz) {
        try {
            return tz != null && !tz.isBlank() ? ZoneId.of(tz) : ZoneId.of("Asia/Kolkata");
        } catch (Exception ex) {
            return ZoneId.of("Asia/Kolkata");
        }
    }

    private AcademicDtos.TimetableEntryDto toDto(TimetableSlot slot, LocalDate effectiveDate) {
        return new AcademicDtos.TimetableEntryDto(
                slot.getPublicId(),
                effectiveDate.getDayOfWeek().name(),
                effectiveDate.toString(),
                slot.getSubject().getPublicId(),
                slot.getSubject().getName(),
                slot.getSubject().getCode(),
                slot.getFacultyName(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getClassroom(),
                slot.getStatus(),
                slot.isChanged(),
                slot.getChangeAlertNote()
        );
    }

    private record ResolvedSlot(TimetableSlot slot, LocalDate effectiveDate) {}
}
