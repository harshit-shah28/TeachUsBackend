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
@Table(name = "colleges")
public class College extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 64)
    private String timezone = "Asia/Kolkata";

    @Column(name = "date_format", nullable = false, length = 32)
    private String dateFormat = "dd MMM yyyy";

    @Column(name = "time_format", nullable = false, length = 32)
    private String timeFormat = "hh:mm a";

    @Column(name = "min_attendance_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal minAttendancePercentage = new BigDecimal("75.00");

    @Column(nullable = false)
    private boolean active = true;
}