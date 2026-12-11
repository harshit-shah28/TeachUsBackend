package com.teachus.backend.repository;

import com.teachus.backend.entity.StudyMaterial;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, Long> {

    @EntityGraph(attributePaths = {"college", "subject", "semester", "course"})
    List<StudyMaterial> findByCollegeIdAndCourseIdAndActiveTrueOrderByUploadedDateDescIdDesc(
            Long collegeId,
            Long courseId
    );

    @EntityGraph(attributePaths = {"college", "subject", "semester", "course"})
    Optional<StudyMaterial> findByPublicIdAndActiveTrue(String publicId);
}
