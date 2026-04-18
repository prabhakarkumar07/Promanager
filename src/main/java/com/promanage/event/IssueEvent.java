package com.promanage.event;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor   // ✅ FIX
@Builder
public class IssueEvent {

    String eventType;
    UUID issueId;
    UUID tenantId;
    UUID actorId;
    String fromStatus;
    String toStatus;
    Instant occurredAt;

    public static IssueEvent created(UUID issueId, UUID tenantId, UUID actorId) {
        return IssueEvent.builder()
                .eventType("CREATED")
                .issueId(issueId)
                .tenantId(tenantId)
                .actorId(actorId)
                .occurredAt(Instant.now())
                .build();
    }

    public static IssueEvent updated(UUID issueId, UUID tenantId, UUID actorId) {
        return IssueEvent.builder()
                .eventType("UPDATED")
                .issueId(issueId)
                .tenantId(tenantId)
                .actorId(actorId)
                .occurredAt(Instant.now())
                .build();
    }

    public static IssueEvent transitioned(UUID issueId, UUID tenantId, UUID actorId,
                                          String from, String to) {
        return IssueEvent.builder()
                .eventType("TRANSITIONED")
                .issueId(issueId)
                .tenantId(tenantId)
                .actorId(actorId)
                .fromStatus(from)
                .toStatus(to)
                .occurredAt(Instant.now())
                .build();
    }
}