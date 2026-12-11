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
@Table(name = "attendance_policies")
public class AttendancePolicyEntity extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false, unique = true)
    private College college;

    @Column(name = "minimum_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal minimumPercentage = new BigDecimal("75.00");

    @Column(name = "count_medical_as_present", nullable = false)
    private boolean countMedicalAsPresent = true;

    @Column(name = "count_on_duty_as_present", nullable = false)
    private boolean countOnDutyAsPresent = true;

    @Column(name = "present_weight", nullable = false, precision = 4, scale = 2)
    private BigDecimal presentWeight = new BigDecimal("1.00");

    @Column(name = "late_weight", nullable = false, precision = 4, scale = 2)
    private BigDecimal lateWeight = new BigDecimal("0.50");

    @Column(name = "on_duty_weight", nullable = false, precision = 4, scale = 2)
    private BigDecimal onDutyWeight = new BigDecimal("1.00");

    @Column(name = "excused_weight", nullable = false, precision = 4, scale = 2)
    private BigDecimal excusedWeight = new BigDecimal("1.00");

    @Column(name = "medical_weight", nullable = false, precision = 4, scale = 2)
    private BigDecimal medicalWeight = new BigDecimal("1.00");

    @Column(name = "absent_weight", nullable = false, precision = 4, scale = 2)
    private BigDecimal absentWeight = new BigDecimal("0.00");
}
