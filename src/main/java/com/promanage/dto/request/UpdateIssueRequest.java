package com.promanage.dto.request;

import com.promanage.entity.Issue;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class UpdateIssueRequest {
    @Size(max = 500) String title;
    @Size(max = 50000) String description;
    Issue.IssueType type;
    Issue.Priority priority;
    UUID assigneeId;
    UUID parentId;
    UUID epicId;
    BigDecimal storyPoints;
    LocalDate dueDate;
    LocalDate startDate;
    String environment;
    String resolution;
    Set<UUID> labelIds;
}
