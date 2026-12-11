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
    name = "student_parent_mappings",
    uniqueConstraints = @UniqueConstraint(name = "uk_spm_student_parent", columnNames = {"student_id", "parent_id"}),
    indexes = @Index(name = "idx_spm_parent", columnList = "parent_id,active")
)
public class StudentParentMapping extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parent_id", nullable = false)
    private Parent parent;

    @Column(nullable = false, length = 64)
    private String relationship;

    @Column(name = "primary_contact", nullable = false)
    private boolean primaryContact = false;

    @Column(nullable = false)
    private boolean active = true;
}