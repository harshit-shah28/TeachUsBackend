package com.teachus.backend.repository;

import com.teachus.backend.entity.AttendanceSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {

    @EntityGraph(attributePaths = {"subject", "semester"})
    List<AttendanceSession> findByCollegeIdAndSemesterIdOrderBySessionDateDescStartTimeDesc(Long collegeId, Long semesterId);
}
