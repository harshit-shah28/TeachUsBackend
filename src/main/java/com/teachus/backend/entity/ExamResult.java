package com.teachus.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
    name = "exam_results",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_exam_results_student_sem_sub_type",
        columnNames = {"student_id", "semester_id", "subject_id", "exam_type"}
    ),
    indexes = @Index(name = "idx_exam_results_student_sem", columnList = "college_id,student_id,semester_id")
)
public class ExamResult extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 64)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    @Column(name = "exam_session_name", nullable = false, length = 150)
    private String examSessionName;

    @Column(name = "exam_type", nullable = false, length = 24)
    private String examType;

    @Column(name = "max_marks", nullable = false)
    private int maxMarks;

    @Column(name = "passing_marks", nullable = false)
    private int passingMarks;

    @Column(name = "obtained_marks", nullable = false)
    private int obtainedMarks;

    @Column(length = 16)
    private String grade;

    @Column(nullable = false)
    private boolean passed = true;

    @Column(length = 255)
    private String remarks;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;
}
