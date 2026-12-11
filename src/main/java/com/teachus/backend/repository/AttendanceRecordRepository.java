package com.teachus.backend.repository;

import com.teachus.backend.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    @EntityGraph(attributePaths = {"session", "session.subject", "session.semester", "session.semester.academicYear"})
    List<AttendanceRecord> findByStudentIdOrderBySessionSessionDateDescSessionStartTimeDesc(Long studentId);

    @EntityGraph(attributePaths = {"session", "session.subject", "session.semester", "session.semester.academicYear"})
    List<AttendanceRecord> findByStudentIdAndSessionSemesterIdOrderBySessionSessionDateDescSessionStartTimeDesc(
            Long studentId,
            Long semesterId
    );
}
