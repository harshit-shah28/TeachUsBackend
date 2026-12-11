package com.teachus.backend.repository;

import com.teachus.backend.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    Optional<Department> findByCollegeIdAndCode(Long collegeId, String code);
}