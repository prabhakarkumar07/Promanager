package com.promanage.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class NotificationResponse {
    UUID id;
    String type;
    UserSummary actor;
    String title;
    String body;
    boolean read;
    Instant readAt;
    String entityType;
    UUID entityId;
    Instant createdAt;
}

