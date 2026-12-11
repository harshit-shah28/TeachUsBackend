package com.teachus.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
    name = "exams",
    indexes = @Index(name = "idx_exams_scope_status", columnList = "college_id,course_id,semester_id,status")
)
public class Exam extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 64)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(name = "exam_type", nullable = false, length = 24)
    private String examType;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(name = "exam_date", nullable = false)
    private LocalDate examDate;

    @Column(name = "start_time", nullable = false, length = 16)
    private String startTime;

    @Column(name = "end_time", nullable = false, length = 16)
    private String endTime;

    @Column(nullable = false, length = 150)
    private String venue;

    @Column(columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "max_marks", nullable = false)
    private int maxMarks = 100;

    @Column(name = "passing_marks", nullable = false)
    private int passingMarks = 40;

    @Column(name = "requires_confirmation", nullable = false)
    private boolean requiresConfirmation = false;
}
