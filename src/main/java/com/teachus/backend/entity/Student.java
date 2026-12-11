package com.teachus.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
    name = "students",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_students_college_roll_sem",
        columnNames = {"college_id", "roll_number", "semester_id"}
    ),
    indexes = {
        @Index(name = "idx_students_college", columnList = "college_id"),
        @Index(name = "idx_students_course_sem", columnList = "course_id,semester_id")
    }
)
public class Student extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @Column(name = "enrollment_number", nullable = false, unique = true, length = 64)
    private String enrollmentNumber;

    @Column(name = "roll_number", nullable = false, length = 64)
    private String rollNumber;

    @Column(name = "class_division", length = 32)
    private String classDivision;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "alternate_phone", length = 32)
    private String alternatePhone;

    @Column(length = 500)
    private String address;

    @Column(name = "date_of_birth", length = 32)
    private String dateOfBirth;

    @Column(name = "blood_group", length = 16)
    private String bloodGroup;

    @Column(name = "guardian_name", length = 150)
    private String guardianName;

    @Column(name = "guardian_phone", length = 32)
    private String guardianPhone;

    @Column(name = "guardian_relation", length = 64)
    private String guardianRelation;

    @Column(name = "can_edit_contact_details", nullable = false)
    private boolean canEditContactDetails = true;

    @Column(name = "attendance_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal attendancePercentage = new BigDecimal("85.00");
}