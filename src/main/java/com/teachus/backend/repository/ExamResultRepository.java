package com.teachus.backend.repository;

import com.teachus.backend.entity.ExamResult;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {

    @EntityGraph(attributePaths = {"subject", "semester", "semester.academicYear", "exam"})
    List<ExamResult> findByStudentIdOrderBySemesterSemesterNumberDescPublishedAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"subject", "semester", "semester.academicYear", "exam"})
    List<ExamResult> findByStudentIdAndSemesterIdOrderBySubjectCodeAsc(Long studentId, Long semesterId);
}
