package com.teachus.backend.repository;

import com.teachus.backend.entity.Semester;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SemesterRepository extends JpaRepository<Semester, Long> {
    Optional<Semester> findByCourseIdAndAcademicYearIdAndSemesterNumber(Long courseId, Long academicYearId, int semesterNumber);
}