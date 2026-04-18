package com.promanage.dto.response;

import com.promanage.entity.Sprint;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class SprintResponse {
    UUID id;
    UUID projectId;
    String name;
    String goal;
    Sprint.SprintStatus status;
    LocalDate startDate;
    LocalDate endDate;
    Instant completedAt;
    int issueCount;
    BigDecimal totalStoryPoints;
    Instant createdAt;
}
