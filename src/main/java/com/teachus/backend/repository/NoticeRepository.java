package com.teachus.backend.repository;

import com.teachus.backend.entity.Notice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    @EntityGraph(attributePaths = {"college", "department", "course", "semester"})
    List<Notice> findByCollegeIdOrderByPublishedAtDesc(Long collegeId);

    @EntityGraph(attributePaths = {"college", "department", "course", "semester"})
    Optional<Notice> findByPublicId(String publicId);
}
