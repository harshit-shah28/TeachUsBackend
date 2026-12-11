package com.teachus.backend.service;

import com.teachus.backend.dto.AcademicDtos;
import com.teachus.backend.entity.Exam;
import com.teachus.backend.entity.ExamConfirmation;
import com.teachus.backend.entity.ExamResult;
import com.teachus.backend.entity.Student;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import com.teachus.backend.repository.ExamConfirmationRepository;
import com.teachus.backend.repository.ExamRepository;
import com.teachus.backend.repository.ExamResultRepository;
import com.teachus.backend.security.TeachUsUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamService {

    private final AcademicAccessService accessService;
    private final ExamRepository examRepository;
    private final ExamConfirmationRepository confirmationRepository;
    private final ExamResultRepository examResultRepository;

    @Transactional(readOnly = true)
    public List<AcademicDtos.ExamDto> getExams(TeachUsUserDetails principal, String studentId, String status) {
        Student student = accessService.resolveAuthorizedStudent(principal, studentId);
        return getExamsForStudent(student, status);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.ExamDto> getExamsForStudent(Student student, String status) {
        List<Exam> exams = examRepository.findByCollegeIdAndCourseIdAndSemesterIdOrderByExamDateAscStartTimeAsc(
                student.getCollege().getId(),
                student.getCourse().getId(),
                student.getSemester().getId()
        );

        Map<Long, ExamConfirmation> confirmations = confirmationRepository.findByStudentId(student.getId())
                .stream()
                .collect(Collectors.toMap(c -> c.getExam().getId(), Function.identity(), (a, b) -> a));

        Map<Long, ExamResult> resultsByExamId = examResultRepository
                .findByStudentIdAndSemesterIdOrderBySubjectCodeAsc(student.getId(), student.getSemester().getId())
                .stream()
                .filter(r -> r.getExam() != null)
                .collect(Collectors.toMap(r -> r.getExam().getId(), Function.identity(), (a, b) -> a));

        return exams.stream()
                .filter(exam -> status == null || status.isBlank()
                        || "ALL".equalsIgnoreCase(status.trim())
                        || exam.getStatus().equalsIgnoreCase(status.trim()))
                .map(exam -> toDto(
                        exam,
                        student,
                        confirmations.get(exam.getId()),
                        resultsByExamId.get(exam.getId())
                ))
                .toList();
    }

    @Transactional
    public AcademicDtos.ExamDto confirmExam(TeachUsUserDetails principal, String examPublicId, boolean confirmed) {
        Student student = accessService.resolveStudentOnly(principal);
        Exam exam = examRepository.findByPublicId(examPublicId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Exam schedule entry was not found."
                ));

        if (!exam.getCollege().getId().equals(student.getCollege().getId())
                || !exam.getCourse().getId().equals(student.getCourse().getId())
                || !exam.getSemester().getId().equals(student.getSemester().getId())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ROLE_FORBIDDEN,
                    "You are not authorized to confirm this examination."
            );
        }

        ExamConfirmation confirmation = confirmationRepository.findByExamIdAndStudentId(exam.getId(), student.getId())
                .orElseGet(() -> {
                    ExamConfirmation created = new ExamConfirmation();
                    created.setExam(exam);
                    created.setStudent(student);
                    created.setSeatNumber(student.getRollNumber() + "-S" + exam.getId());
                    return created;
                });
        confirmation.setConfirmed(confirmed);
        confirmation.setConfirmedAt(confirmed ? Instant.now() : null);
        if (confirmation.getSeatNumber() == null || confirmation.getSeatNumber().isBlank()) {
            confirmation.setSeatNumber(student.getRollNumber() + "-S" + exam.getId());
        }
        confirmation = confirmationRepository.save(confirmation);

        ExamResult linkedResult = examResultRepository
                .findByStudentIdAndSemesterIdOrderBySubjectCodeAsc(student.getId(), student.getSemester().getId())
                .stream()
                .filter(r -> r.getExam() != null && r.getExam().getId().equals(exam.getId()))
                .findFirst()
                .orElse(null);

        return toDto(exam, student, confirmation, linkedResult);
    }

    private AcademicDtos.ExamDto toDto(
            Exam exam,
            Student student,
            ExamConfirmation confirmation,
            ExamResult linkedResult
    ) {
        String seatNumber = confirmation != null && confirmation.getSeatNumber() != null
                ? confirmation.getSeatNumber()
                : student.getRollNumber() + "-S" + exam.getId();
        boolean confirmedByStudent = confirmation != null && confirmation.isConfirmed();
        Integer obtainedMarks = linkedResult != null ? linkedResult.getObtainedMarks() : null;
        String grade = linkedResult != null ? linkedResult.getGrade() : null;

        return new AcademicDtos.ExamDto(
                exam.getPublicId(),
                exam.getTitle(),
                exam.getSubject().getPublicId(),
                exam.getSubject().getName(),
                exam.getSubject().getCode(),
                exam.getExamType(),
                exam.getStatus(),
                exam.getExamDate().toString(),
                exam.getStartTime(),
                exam.getEndTime(),
                exam.getVenue(),
                seatNumber,
                exam.getInstructions(),
                exam.getMaxMarks(),
                exam.getPassingMarks(),
                obtainedMarks,
                grade,
                confirmedByStudent,
                exam.isRequiresConfirmation()
        );
    }
}
