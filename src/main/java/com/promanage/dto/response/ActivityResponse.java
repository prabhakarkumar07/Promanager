package com.promanage.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ActivityResponse {
    UUID id;
    String entityType;
    UUID entityId;
    UserSummary actor;
    String action;
    String fieldName;
    String oldValue;
    String newValue;
    Instant createdAt;
}

