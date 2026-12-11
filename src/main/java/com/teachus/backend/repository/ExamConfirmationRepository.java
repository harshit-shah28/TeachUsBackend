package com.teachus.backend.repository;

import com.teachus.backend.entity.ExamConfirmation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamConfirmationRepository extends JpaRepository<ExamConfirmation, Long> {
    List<ExamConfirmation> findByStudentId(Long studentId);

    Optional<ExamConfirmation> findByExamIdAndStudentId(Long examId, Long studentId);
}
