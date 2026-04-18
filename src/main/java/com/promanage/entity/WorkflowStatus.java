package com.promanage.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "workflow_statuses")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WorkflowStatus extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workflow_id", nullable = false)
    private Workflow workflow;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 7)
    private String color;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private StatusCategory category = StatusCategory.IN_PROGRESS;

    @Column(nullable = false)
    @Builder.Default
    private int position = 0;

    @Column(name = "is_initial", nullable = false)
    @Builder.Default
    private boolean initial = false;

    @Column(name = "is_final", nullable = false)
    @Builder.Default
    private boolean finalStatus = false;

    public enum StatusCategory { TODO, IN_PROGRESS, DONE }
}

// ─── Workflow ─────────────────────────────────────────────────────────────────
