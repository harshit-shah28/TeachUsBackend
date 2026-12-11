package com.teachus.backend.repository;

import com.teachus.backend.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findByCollegeIdAndCode(Long collegeId, String code);
}