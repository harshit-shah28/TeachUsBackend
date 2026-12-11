package com.teachus.backend.repository;

import com.teachus.backend.entity.Parent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ParentRepository extends JpaRepository<Parent, Long> {

    @EntityGraph(attributePaths = {"user", "college"})
    Optional<Parent> findByUserId(Long userId);
}