package com.teachus.backend.repository;

import com.teachus.backend.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findByPublicId(String publicId);

    Optional<Subject> findByCollegeIdAndCodeAndSemesterId(Long collegeId, String code, Long semesterId);

    List<Subject> findByCollegeIdAndSemesterIdOrderByCodeAsc(Long collegeId, Long semesterId);
}
