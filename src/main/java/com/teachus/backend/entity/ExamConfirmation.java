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
    name = "exam_confirmations",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_exam_conf_exam_student",
        columnNames = {"exam_id", "student_id"}
    )
)
public class ExamConfirmation extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(nullable = false)
    private boolean confirmed = true;

    @Column(name = "seat_number", length = 32)
    private String seatNumber;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;
}
