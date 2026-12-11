package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.entity.AttendancePolicyEntity;
import com.teachus.backend.entity.AttendanceRecord;
import com.teachus.backend.entity.AttendanceSession;
import com.teachus.backend.entity.Student;
import com.teachus.backend.entity.StudentSubjectEnrollment;
import com.teachus.backend.entity.Subject;
import com.teachus.backend.repository.AttendancePolicyRepository;
import com.teachus.backend.repository.AttendanceRecordRepository;
import com.teachus.backend.repository.StudentSubjectEnrollmentRepository;
import com.teachus.backend.security.TeachUsUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AcademicAccessService accessService;
    private final AttendancePolicyRepository policyRepository;
    private final AttendanceRecordRepository recordRepository;
    private final StudentSubjectEnrollmentRepository enrollmentRepository;

    @Transactional(readOnly = true)
    public AcademicDtos.AttendanceOverviewDto getAttendanceOverview(
            TeachUsUserDetails principal,
            String studentId,
            String academicYear,
            String semesterFilter
    ) {
        Student student = accessService.resolveAuthorizedStudent(principal, studentId);
        return buildOverviewForStudent(student, academicYear, semesterFilter);
    }

    @Transactional(readOnly = true)
    public AcademicDtos.AttendanceOverviewDto buildOverviewForStudent(
            Student student,
            String academicYear,
            String semesterFilter
    ) {
        AcademicDtos.AttendancePolicyDto policy = resolvePolicy(student);
        List<AttendanceRecord> allRecords = recordRepository
                .findByStudentIdOrderBySessionSessionDateDescSessionStartTimeDesc(student.getId());

        List<AttendanceRecord> yearFiltered = allRecords.stream()
                .filter(r -> academicYear == null || academicYear.isBlank()
                        || r.getSession().getSemester().getAcademicYear().getLabel().equalsIgnoreCase(academicYear.trim()))
                .toList();

        List<AttendanceRecord> semesterRecords = yearFiltered.stream()
                .filter(r -> semesterFilter == null || semesterFilter.isBlank()
                        ? r.getSession().getSemester().getId().equals(student.getSemester().getId())
                        : accessService.matchesSemesterFilter(r.getSession().getSemester(), semesterFilter))
                .toList();

        Aggregate overallAgg = aggregateRecords(yearFiltered, policy);
        Aggregate semesterAgg = aggregateRecords(semesterRecords, policy);

        List<StudentSubjectEnrollment> enrollments = enrollmentRepository
                .findByStudentIdAndActiveTrueOrderBySubjectCodeAsc(student.getId());

        Map<Long, Subject> subjectMap = new LinkedHashMap<>();
        for (StudentSubjectEnrollment enrollment : enrollments) {
            Subject sub = enrollment.getSubject();
            if (semesterFilter == null || semesterFilter.isBlank()
                    ? sub.getSemester().getId().equals(student.getSemester().getId())
                    : accessService.matchesSemesterFilter(sub.getSemester(), semesterFilter)) {
                subjectMap.put(sub.getId(), sub);
            }
        }
        for (AttendanceRecord r : semesterRecords) {
            subjectMap.putIfAbsent(r.getSession().getSubject().getId(), r.getSession().getSubject());
        }

        Map<Long, List<AttendanceRecord>> recordsBySubject = new LinkedHashMap<>();
        for (AttendanceRecord r : semesterRecords) {
            recordsBySubject.computeIfAbsent(r.getSession().getSubject().getId(), k -> new ArrayList<>()).add(r);
        }

        List<AcademicDtos.SubjectAttendanceDto> subjectBreakdowns = new ArrayList<>();
        for (Subject subject : subjectMap.values()) {
            Aggregate subAgg = aggregateRecords(recordsBySubject.getOrDefault(subject.getId(), List.of()), policy);
            subjectBreakdowns.add(new AcademicDtos.SubjectAttendanceDto(
                    subject.getPublicId(),
                    subject.getCode(),
                    subject.getName(),
                    subject.getFacultyName(),
                    subAgg.totalLectures,
                    subAgg.presentLectures,
                    subAgg.absentLectures,
                    subAgg.otherLectures,
                    roundOneDecimal(subAgg.weightedPresent),
                    subAgg.percentage,
                    policy.minimumPercentage(),
                    subAgg.shortage,
                    subAgg.lecturesNeeded
            ));
        }

        Map<YearMonth, List<AttendanceRecord>> byMonth = new TreeMap<>();
        for (AttendanceRecord r : semesterRecords) {
            YearMonth ym = YearMonth.from(r.getSession().getSessionDate());
            byMonth.computeIfAbsent(ym, k -> new ArrayList<>()).add(r);
        }

        List<AcademicDtos.MonthlyAttendanceDto> monthlyTrend = new ArrayList<>();
        for (Map.Entry<YearMonth, List<AttendanceRecord>> entry : byMonth.entrySet()) {
            YearMonth ym = entry.getKey();
            Aggregate monthAgg = aggregateRecords(entry.getValue(), policy);
            String monthLabel = ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.US) + " " + ym.getYear();
            monthlyTrend.add(new AcademicDtos.MonthlyAttendanceDto(
                    ym.getYear(),
                    ym.getMonthValue(),
                    monthLabel,
                    monthAgg.totalLectures,
                    monthAgg.presentLectures,
                    monthAgg.absentLectures,
                    monthAgg.otherLectures,
                    monthAgg.percentage
            ));
        }

        List<AcademicDtos.AttendanceRecordDto> recentHistory = semesterRecords.stream()
                .limit(15)
                .map(this::toRecordDto)
                .toList();

        long shortageSubjects = subjectBreakdowns.stream().filter(AcademicDtos.SubjectAttendanceDto::shortage).count();
        boolean hasShortageAlert = (overallAgg.totalLectures > 0 && overallAgg.shortage)
                || (semesterAgg.totalLectures > 0 && semesterAgg.shortage)
                || shortageSubjects > 0;

        String shortageMessage = null;
        if (overallAgg.totalLectures > 0 && overallAgg.shortage) {
            shortageMessage = String.format(Locale.US,
                    "Overall attendance (%.1f%%) is below the %.1f%% minimum requirement. Attend %d more lecture(s) continuously.",
                    overallAgg.percentage, policy.minimumPercentage(), overallAgg.lecturesNeeded);
        } else if (shortageSubjects > 0) {
            shortageMessage = "Attention: Attendance shortage detected in " + shortageSubjects + " subject(s).";
        }

        String resolvedSemester = (semesterFilter != null && !semesterFilter.isBlank())
                ? semesterFilter.trim()
                : student.getSemester().getLabel();
        String resolvedAcademicYear = (academicYear != null && !academicYear.isBlank())
                ? academicYear.trim()
                : student.getAcademicYear().getLabel();

        return new AcademicDtos.AttendanceOverviewDto(
                resolvedAcademicYear,
                resolvedSemester,
                semesterAgg.totalLectures,
                semesterAgg.presentLectures,
                semesterAgg.absentLectures,
                semesterAgg.otherLectures,
                overallAgg.totalLectures > 0 ? overallAgg.percentage : student.getAttendancePercentage().doubleValue(),
                semesterAgg.totalLectures > 0 ? semesterAgg.percentage : student.getAttendancePercentage().doubleValue(),
                policy.minimumPercentage(),
                hasShortageAlert,
                shortageMessage,
                policy,
                subjectBreakdowns,
                monthlyTrend,
                recentHistory
        );
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.AttendanceRecordDto> getAttendanceHistory(
            TeachUsUserDetails principal,
            String studentId,
            String subjectId,
            Integer month,
            Integer year
    ) {
        Student student = accessService.resolveAuthorizedStudent(principal, studentId);
        List<AttendanceRecord> records = recordRepository
                .findByStudentIdOrderBySessionSessionDateDescSessionStartTimeDesc(student.getId());

        return records.stream()
                .filter(r -> subjectId == null || subjectId.isBlank()
                        || r.getSession().getSubject().getPublicId().equals(subjectId.trim()))
                .filter(r -> month == null || r.getSession().getSessionDate().getMonthValue() == month)
                .filter(r -> year == null || r.getSession().getSessionDate().getYear() == year)
                .map(this::toRecordDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.AttendanceRecordDto> getRecentAttendanceForStudent(Student student, int limit) {
        return recordRepository.findByStudentIdOrderBySessionSessionDateDescSessionStartTimeDesc(student.getId())
                .stream()
                .limit(limit)
                .map(this::toRecordDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public double getEffectiveAttendancePercentage(Student student) {
        AcademicDtos.AttendancePolicyDto policy = resolvePolicy(student);
        List<AttendanceRecord> records = recordRepository
                .findByStudentIdOrderBySessionSessionDateDescSessionStartTimeDesc(student.getId());
        if (records.isEmpty()) {
            return student.getAttendancePercentage().doubleValue();
        }
        Aggregate agg = aggregateRecords(records, policy);
        return agg.totalLectures > 0 ? agg.percentage : student.getAttendancePercentage().doubleValue();
    }

    public AcademicDtos.AttendanceRecordDto toRecordDto(AttendanceRecord record) {
        AttendanceSession session = record.getSession();
        Subject subject = session.getSubject();
        String status = session.isCancelled() ? "CANCELLED" : record.getStatus();
        return new AcademicDtos.AttendanceRecordDto(
                record.getPublicId(),
                session.getSessionDate().toString(),
                subject.getPublicId(),
                subject.getName(),
                subject.getCode(),
                session.getFacultyName(),
                session.getStartTime(),
                session.getEndTime(),
                status,
                record.getRemarks(),
                record.getWeightOverride() != null ? record.getWeightOverride().doubleValue() : null
        );
    }

    private AcademicDtos.AttendancePolicyDto resolvePolicy(Student student) {
        AttendancePolicyEntity entity = policyRepository.findByCollegeId(student.getCollege().getId()).orElse(null);
        double minPct = entity != null
                ? entity.getMinimumPercentage().doubleValue()
                : student.getCollege().getMinAttendancePercentage().doubleValue();
        boolean countMedical = entity == null || entity.isCountMedicalAsPresent();
        boolean countOnDuty = entity == null || entity.isCountOnDutyAsPresent();

        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("PRESENT", entity != null ? entity.getPresentWeight().doubleValue() : 1.0);
        weights.put("LATE", entity != null ? entity.getLateWeight().doubleValue() : 0.5);
        weights.put("ON_DUTY", countOnDuty ? (entity != null ? entity.getOnDutyWeight().doubleValue() : 1.0) : 0.0);
        weights.put("EXCUSED", entity != null ? entity.getExcusedWeight().doubleValue() : 1.0);
        weights.put("MEDICAL", countMedical ? (entity != null ? entity.getMedicalWeight().doubleValue() : 1.0) : 0.0);
        weights.put("ABSENT", entity != null ? entity.getAbsentWeight().doubleValue() : 0.0);
        weights.put("CANCELLED", -1.0);
        return new AcademicDtos.AttendancePolicyDto(minPct, countMedical, countOnDuty, weights);
    }

    private Aggregate aggregateRecords(List<AttendanceRecord> records, AcademicDtos.AttendancePolicyDto policy) {
        int totalCounted = 0;
        int presentCount = 0;
        int absentCount = 0;
        int otherCount = 0;
        double weightedSum = 0.0;

        for (AttendanceRecord record : records) {
            String rawStatus = record.getSession().isCancelled() ? "CANCELLED" : record.getStatus();
            String status = rawStatus != null ? rawStatus.trim().toUpperCase(Locale.US) : "ABSENT";
            double weight = resolveWeight(status, record, policy);
            if (weight < 0.0) {
                continue;
            }
            totalCounted++;
            weightedSum += weight;
            if ("PRESENT".equals(status)) {
                presentCount++;
            } else if ("ABSENT".equals(status)) {
                absentCount++;
            } else {
                otherCount++;
            }
        }

        if (totalCounted == 0) {
            return new Aggregate(0, presentCount, absentCount, otherCount, 0.0, 0.0, false, 0);
        }

        double pct = Math.min(100.0, Math.max(0.0, (weightedSum / totalCounted) * 100.0));
        double roundedPct = roundOneDecimal(pct);
        boolean shortage = roundedPct < policy.minimumPercentage();

        double targetRatio = policy.minimumPercentage() / 100.0;
        int needed = 0;
        if (shortage && targetRatio > 0.0 && targetRatio < 1.0) {
            double raw = ((targetRatio * totalCounted) - weightedSum) / (1.0 - targetRatio);
            needed = Math.max(0, (int) Math.ceil(raw));
        }
        return new Aggregate(totalCounted, presentCount, absentCount, otherCount, weightedSum, roundedPct, shortage, needed);
    }

    private double resolveWeight(String status, AttendanceRecord record, AcademicDtos.AttendancePolicyDto policy) {
        if (record.getWeightOverride() != null) {
            return record.getWeightOverride().doubleValue();
        }
        if ("MEDICAL".equals(status) && !policy.countMedicalAsPresent()) {
            return 0.0;
        }
        if ("ON_DUTY".equals(status) && !policy.countOnDutyAsPresent()) {
            return 0.0;
        }
        Double configured = policy.statusWeights().get(status);
        if (configured != null) {
            return configured;
        }
        return switch (status) {
            case "PRESENT" -> 1.0;
            case "CANCELLED" -> -1.0;
            default -> 0.0;
        };
    }

    private double roundOneDecimal(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private record Aggregate(
            int totalLectures,
            int presentLectures,
            int absentLectures,
            int otherLectures,
            double weightedPresent,
            double percentage,
            boolean shortage,
            int lecturesNeeded
    ) {}
}
