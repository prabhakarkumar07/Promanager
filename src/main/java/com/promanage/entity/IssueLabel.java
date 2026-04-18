package com.promanage.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "issue_labels")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IssueLabel extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 7)
    private String color;
}

// ─── ActivityLog ─────────────────────────────────────────────────────────────
