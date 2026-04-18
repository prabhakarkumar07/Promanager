package com.promanage.dto.response;

import com.promanage.entity.Issue;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class IssueResponse {
    UUID id;
    String key;
    Long issueNumber;
    String title;
    String description;
    Issue.IssueType type;
    Issue.Priority priority;
    StatusResponse status;
    UserSummary reporter;
    UserSummary assignee;
    IssueSummary parent;
    IssueSummary epic;
    ProjectSummary project;
    BigDecimal storyPoints;
    LocalDate dueDate;
    LocalDate startDate;
    String environment;
    String resolution;
    Instant resolvedAt;
    List<LabelResponse> labels;
    int commentCount;
    int attachmentCount;
    int watcherCount;
    Instant createdAt;
    Instant updatedAt;
}
