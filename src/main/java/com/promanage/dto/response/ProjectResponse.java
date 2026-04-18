package com.promanage.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ProjectResponse {
    UUID id;
    String key;
    String name;
    String description;
    String avatarUrl;
    String visibility;
    UserSummary owner;
    boolean archived;
    long issueCount;
    int memberCount;
    Instant createdAt;
    Instant updatedAt;
}
