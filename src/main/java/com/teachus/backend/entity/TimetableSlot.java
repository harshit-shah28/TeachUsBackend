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
    name = "timetable_slots",
    indexes = @Index(name = "idx_timetable_class_scope", columnList = "college_id,course_id,semester_id,class_division")
)
public class TimetableSlot extends BaseAuditEntity {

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

    @Column(name = "class_division", length = 32)
    private String classDivision;

    @Column(name = "day_of_week", nullable = false, length = 16)
    private String dayOfWeek;

    @Column(name = "slot_date")
    private LocalDate slotDate;

    @Column(name = "start_time", nullable = false, length = 16)
    private String startTime;

    @Column(name = "end_time", nullable = false, length = 16)
    private String endTime;

    @Column(name = "faculty_name", nullable = false, length = 150)
    private String facultyName;

    @Column(nullable = false, length = 80)
    private String classroom;

    @Column(nullable = false, length = 24)
    private String status = "SCHEDULED";

    @Column(name = "is_changed", nullable = false)
    private boolean isChanged = false;

    @Column(name = "change_alert_note", length = 255)
    private String changeAlertNote;
}
