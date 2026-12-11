package com.teachus.backend.repository;

import com.teachus.backend.entity.AttendancePolicyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AttendancePolicyRepository extends JpaRepository<AttendancePolicyEntity, Long> {
    Optional<AttendancePolicyEntity> findByCollegeId(Long collegeId);
}
