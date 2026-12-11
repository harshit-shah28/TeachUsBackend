package com.teachus.backend.repository;

import com.teachus.backend.entity.StudentSubjectEnrollment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentSubjectEnrollmentRepository extends JpaRepository<StudentSubjectEnrollment, Long> {

    @EntityGraph(attributePaths = {"subject", "subject.semester", "subject.department", "subject.course"})
    List<StudentSubjectEnrollment> findByStudentIdAndActiveTrueOrderBySubjectCodeAsc(Long studentId);

    boolean existsByStudentIdAndSubjectIdAndActiveTrue(Long studentId, Long subjectId);
}
