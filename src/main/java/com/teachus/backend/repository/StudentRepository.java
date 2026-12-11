package com.teachus.backend.repository;

import com.teachus.backend.entity.Student;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    @EntityGraph(attributePaths = {"user", "college", "department", "course", "academicYear", "semester"})
    Optional<Student> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "college", "department", "course", "academicYear", "semester"})
    Optional<Student> findByUserPublicId(String publicId);

    Optional<Student> findByEnrollmentNumber(String enrollmentNumber);
}