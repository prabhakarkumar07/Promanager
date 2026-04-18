package com.promanage.dto.response;

import com.promanage.entity.Issue;
import lombok.*;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class IssueSummary {
    UUID id;
    String key;
    String title;
    Issue.IssueType type;
    Issue.Priority priority;
}
