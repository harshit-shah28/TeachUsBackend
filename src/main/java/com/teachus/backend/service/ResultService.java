package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.entity.ExamResult;
import com.teachus.backend.entity.Semester;
import com.teachus.backend.entity.Student;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.ExamResultRepository;
import com.teachus.backend.security.TeachUsUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ResultService {

    private final AcademicAccessService accessService;
    private final ExamResultRepository examResultRepository;

    @Transactional(readOnly = true)
    public AcademicDtos.StudentResultsDto getResults(
            TeachUsUserDetails principal,
            String studentId,
            String semesterFilter,
            String academicYearFilter
    ) {
        Student student = accessService.resolveAuthorizedStudent(principal, studentId);
        List<ExamResult> allResults = examResultRepository
                .findByStudentIdOrderBySemesterSemesterNumberDescPublishedAtDesc(student.getId());

        List<ExamResult> filtered = allResults.stream()
                .filter(r -> accessService.matchesSemesterFilter(r.getSemester(), semesterFilter))
                .filter(r -> academicYearFilter == null || academicYearFilter.isBlank()
                        || r.getSemester().getAcademicYear().getLabel().equalsIgnoreCase(academicYearFilter.trim()))
                .toList();

        Map<Long, List<ExamResult>> bySemester = new LinkedHashMap<>();
        for (ExamResult r : filtered) {
            bySemester.computeIfAbsent(r.getSemester().getId(), k -> new ArrayList<>()).add(r);
        }

        List<AcademicDtos.SemesterResultDto> semesterDtos = bySemester.values().stream()
                .map(this::buildSemesterDto)
                .sorted(Comparator.comparingInt(AcademicDtos.SemesterResultDto::semesterNumber).reversed())
                .toList();

        int overallMax = semesterDtos.stream().mapToInt(AcademicDtos.SemesterResultDto::totalMaxMarks).sum();
        int overallObtained = semesterDtos.stream().mapToInt(AcademicDtos.SemesterResultDto::totalMarksObtained).sum();
        double overallPct = overallMax > 0 ? roundTwoDecimals((overallObtained * 100.0) / overallMax) : 0.0;
        String overallGrade = overallMax > 0 ? resolveOverallGrade(overallPct) : "N/A";

        return new AcademicDtos.StudentResultsDto(
                student.getUser().getPublicId(),
                student.getUser().getDisplayName(),
                student.getEnrollmentNumber(),
                overallMax,
                overallObtained,
                overallPct,
                overallGrade,
                semesterDtos
        );
    }

    @Transactional(readOnly = true)
    public AcademicDtos.SemesterResultDto getSemesterResult(
            TeachUsUserDetails principal,
            String semesterIdentifier,
            String studentId
    ) {
        AcademicDtos.StudentResultsDto results = getResults(principal, studentId, semesterIdentifier, null);
        if (results.semesters().isEmpty()) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    ErrorCode.RESOURCE_NOT_FOUND,
                    "No examination results found for the requested semester."
            );
        }
        return results.semesters().get(0);
    }

    private AcademicDtos.SemesterResultDto buildSemesterDto(List<ExamResult> rows) {
        Semester sem = rows.get(0).getSemester();
        List<AcademicDtos.SubjectResultDto> subjectDtos = rows.stream()
                .sorted(Comparator.comparing(r -> r.getSubject().getCode()))
                .map(this::toSubjectResultDto)
                .toList();

        int totalMax = rows.stream().mapToInt(ExamResult::getMaxMarks).sum();
        int totalObtained = rows.stream().mapToInt(ExamResult::getObtainedMarks).sum();
        double pct = totalMax > 0 ? roundTwoDecimals((totalObtained * 100.0) / totalMax) : 0.0;
        boolean allPassed = rows.stream().allMatch(ExamResult::isPassed);
        String semGrade = allPassed ? resolveOverallGrade(pct) : "FAIL";

        return new AcademicDtos.SemesterResultDto(
                String.valueOf(sem.getId()),
                sem.getLabel(),
                sem.getSemesterNumber(),
                sem.getAcademicYear().getLabel(),
                totalMax,
                totalObtained,
                pct,
                semGrade,
                allPassed,
                subjectDtos
        );
    }

    private AcademicDtos.SubjectResultDto toSubjectResultDto(ExamResult result) {
        double pct = result.getMaxMarks() > 0
                ? roundTwoDecimals((result.getObtainedMarks() * 100.0) / result.getMaxMarks())
                : 0.0;
        String grade = result.getGrade() != null && !result.getGrade().isBlank()
                ? result.getGrade()
                : (result.isPassed() ? resolveOverallGrade(pct) : "F");

        return new AcademicDtos.SubjectResultDto(
                result.getPublicId(),
                result.getSubject().getPublicId(),
                result.getSubject().getCode(),
                result.getSubject().getName(),
                result.getExamSessionName(),
                result.getExamType(),
                result.getMaxMarks(),
                result.getPassingMarks(),
                result.getObtainedMarks(),
                pct,
                grade,
                result.isPassed(),
                result.getRemarks(),
                result.getPublishedAt().toString()
        );
    }

    private String resolveOverallGrade(double pct) {
        if (pct >= 90.0) return "A+";
        if (pct >= 80.0) return "A";
        if (pct >= 70.0) return "B+";
        if (pct >= 60.0) return "B";
        if (pct >= 50.0) return "C";
        if (pct >= 40.0) return "D";
        return "F";
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
