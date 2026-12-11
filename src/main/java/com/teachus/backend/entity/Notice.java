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
    name = "notices",
    indexes = @Index(name = "idx_notices_college_cat_pub", columnList = "college_id,category,published_at")
)
public class Notice extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 64)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id")
    private Semester semester;

    @Column(name = "class_division", length = 32)
    private String classDivision;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 32)
    private String category;

    @Column(name = "publishing_authority", nullable = false, length = 150)
    private String publishingAuthority;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    @Column(name = "attachment_name", length = 255)
    private String attachmentName;

    @Column(name = "attachment_type", length = 32)
    private String attachmentType;

    @Column(name = "attachment_size_bytes", nullable = false)
    private long attachmentSizeBytes = 0L;

    @Column(name = "attachment_storage_key", length = 255)
    private String attachmentStorageKey;
}
