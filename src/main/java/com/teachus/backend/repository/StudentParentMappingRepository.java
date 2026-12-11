package com.teachus.backend.repository;

import com.teachus.backend.entity.StudentParentMapping;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentParentMappingRepository extends JpaRepository<StudentParentMapping, Long> {

    @EntityGraph(attributePaths = {
        "student", "student.user", "student.college",
        "student.department", "student.course", "student.academicYear", "student.semester"
    })
    List<StudentParentMapping> findByParentIdAndActiveTrueOrderByPrimaryContactDescIdAsc(Long parentId);

    @EntityGraph(attributePaths = {
        "student", "student.user", "student.college",
        "student.department", "student.course", "student.academicYear", "student.semester"
    })
    Optional<StudentParentMapping> findByParentIdAndStudentUserPublicIdAndActiveTrue(Long parentId, String studentPublicId);

    boolean existsByParentIdAndStudentUserPublicIdAndActiveTrue(Long parentId, String studentPublicId);
}