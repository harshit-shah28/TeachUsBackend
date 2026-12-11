package com.teachus.backend.repository;

import com.teachus.backend.entity.Exam;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    @EntityGraph(attributePaths = {"subject", "semester", "course", "college"})
    List<Exam> findByCollegeIdAndCourseIdAndSemesterIdOrderByExamDateAscStartTimeAsc(
            Long collegeId,
            Long courseId,
            Long semesterId
    );

    @EntityGraph(attributePaths = {"subject", "semester", "course", "college"})
    Optional<Exam> findByPublicId(String publicId);
}
