package com.promanage.event;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor   // ✅ FIX
@Builder
public class NotificationEvent {

    String type;
    UUID recipientId;
    UUID actorId;
    UUID tenantId;
    String entityType;
    UUID entityId;
    String title;
    String body;
    Instant occurredAt;
}