package com.teachus.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
    name = "semesters",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_semesters_course_year_num",
        columnNames = {"course_id", "academic_year_id", "semester_number"}
    )
)
public class Semester extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(name = "semester_number", nullable = false)
    private int semesterNumber;

    @Column(nullable = false, length = 64)
    private String label;

    @Column(name = "current_semester", nullable = false)
    private boolean currentSemester = false;
}