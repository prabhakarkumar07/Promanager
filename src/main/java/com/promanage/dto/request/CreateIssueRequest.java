package com.promanage.dto.request;

import com.promanage.entity.Issue;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CreateIssueRequest {
    @NotNull UUID projectId;
    @NotBlank @Size(max = 500) String title;
    @Size(max = 50000) String description;
    @NotNull Issue.IssueType type;
    Issue.Priority priority;
    UUID assigneeId;
    UUID parentId;
    UUID epicId;
    UUID statusId;
    BigDecimal storyPoints;
    LocalDate dueDate;
    LocalDate startDate;
    Set<UUID> labelIds;
}
