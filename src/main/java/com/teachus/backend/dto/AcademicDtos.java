package com.teachus.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

public final class AcademicDtos {

    private AcademicDtos() {
    }

    @Schema(description = "College attendance calculation policy")
    public record AttendancePolicyDto(
        double minimumPercentage,
        boolean countMedicalAsPresent,
        boolean countOnDutyAsPresent,
        Map<String, Double> statusWeights
    ) {}

    @Schema(description = "Subject-wise attendance aggregate")
    public record SubjectAttendanceDto(
        String subjectId,
        String subjectCode,
        String subjectName,
        String facultyName,
        int totalLectures,
        int presentLectures,
        int absentLectures,
        int otherStatusLectures,
        double weightedPresent,
        double percentage,
        double minimumRequired,
        boolean shortage,
        int lecturesNeeded
    ) {}

    @Schema(description = "Monthly attendance trend entry")
    public record MonthlyAttendanceDto(
        int year,
        int month,
        String monthLabel,
        int totalLectures,
        int presentLectures,
        int absentLectures,
        int otherLectures,
        double percentage
    ) {}

    @Schema(description = "Individual lecture attendance record")
    public record AttendanceRecordDto(
        String id,
        String date,
        String subjectId,
        String subjectName,
        String subjectCode,
        String facultyName,
        String startTime,
        String endTime,
        String status,
        String remarks,
        Double weightOverride
    ) {}

    @Schema(description = "Complete attendance overview payload")
    public record AttendanceOverviewDto(
        String academicYear,
        String semester,
        int totalLectures,
        int presentLectures,
        int absentLectures,
        int otherLectures,
        double overallPercentage,
        double semesterPercentage,
        double minimumRequiredPercentage,
        boolean hasShortageAlert,
        String shortageMessage,
        AttendancePolicyDto policy,
        List<SubjectAttendanceDto> subjects,
        List<MonthlyAttendanceDto> monthlyTrend,
        List<AttendanceRecordDto> recentHistory
    ) {}

    @Schema(description = "Class timetable slot")
    public record TimetableEntryDto(
        String id,
        String dayOfWeek,
        String date,
        String subjectId,
        String subjectName,
        String subjectCode,
        String facultyName,
        String startTime,
        String endTime,
        String classroom,
        String status,
        @JsonProperty("isChanged") boolean isChanged,
        String changeAlertNote
    ) {}

    @Schema(description = "Examination schedule and result status item")
    public record ExamDto(
        String id,
        String title,
        String subjectId,
        String subjectName,
        String subjectCode,
        String examType,
        String status,
        String examDate,
        String startTime,
        String endTime,
        String venue,
        String seatNumber,
        String instructions,
        int maxMarks,
        int passingMarks,
        Integer obtainedMarks,
        String grade,
        boolean confirmedByStudent,
        boolean requiresConfirmation
    ) {}

    @Schema(description = "Student exam confirmation request")
    public record ExamConfirmRequest(
        boolean confirmed
    ) {}

    @Schema(description = "Subject-wise examination result")
    public record SubjectResultDto(
        String id,
        String subjectId,
        String subjectCode,
        String subjectName,
        String examSessionName,
        String examType,
        int maxMarks,
        int passingMarks,
        int obtainedMarks,
        double percentage,
        String grade,
        boolean passed,
        String remarks,
        String publishedAt
    ) {}

    @Schema(description = "Semester-wise consolidated result")
    public record SemesterResultDto(
        String semesterId,
        String semesterLabel,
        int semesterNumber,
        String academicYear,
        int totalMaxMarks,
        int totalMarksObtained,
        double percentage,
        String grade,
        boolean allPassed,
        List<SubjectResultDto> subjects
    ) {}

    @Schema(description = "Student examination results overview")
    public record StudentResultsDto(
        String studentId,
        String studentName,
        String enrollmentNumber,
        int totalMaxMarks,
        int totalMarksObtained,
        double overallPercentage,
        String overallGrade,
        List<SemesterResultDto> semesters
    ) {}

    @Schema(description = "Official college/department/class notice")
    public record NoticeDto(
        String id,
        String title,
        String description,
        String category,
        String publishingAuthority,
        String publishedAt,
        @JsonProperty("read") boolean read,
        boolean hasAttachment,
        String attachmentName,
        String attachmentType,
        long attachmentSizeBytes,
        String attachmentEndpoint
    ) {}

    @Schema(description = "Study material item with authorized download endpoint")
    public record StudyMaterialDto(
        String id,
        String title,
        String description,
        String subjectId,
        String subjectName,
        String subjectCode,
        String semester,
        String facultyName,
        String uploadedDate,
        String fileName,
        String fileType,
        long fileSizeBytes,
        String downloadEndpoint
    ) {}

    @Schema(description = "In-app notification entry")
    public record NotificationDto(
        String id,
        String title,
        String message,
        String type,
        String createdAt,
        @JsonProperty("read") boolean read,
        String targetScreen,
        String targetId
    ) {}
}
