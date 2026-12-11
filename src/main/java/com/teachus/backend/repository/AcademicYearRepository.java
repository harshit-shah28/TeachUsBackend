package com.teachus.backend.repository;

import com.teachus.backend.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    Optional<AcademicYear> findByCollegeIdAndLabel(Long collegeId, String label);
}