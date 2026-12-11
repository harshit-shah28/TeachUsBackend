package com.teachus.backend.repository;

import com.teachus.backend.entity.TimetableSlot;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimetableSlotRepository extends JpaRepository<TimetableSlot, Long> {

    @EntityGraph(attributePaths = {"subject", "semester", "course"})
    List<TimetableSlot> findByCollegeIdAndCourseIdAndSemesterIdOrderByStartTimeAsc(
            Long collegeId,
            Long courseId,
            Long semesterId
    );
}
