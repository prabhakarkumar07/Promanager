package com.promanage.util;

import com.promanage.dto.response.IssueResponse;
import com.promanage.dto.response.IssueSummary;
import com.promanage.dto.response.LabelResponse;
import com.promanage.dto.response.ProjectSummary;
import com.promanage.dto.response.StatusResponse;
import com.promanage.dto.response.UserSummary;
import com.promanage.entity.Issue;
import com.promanage.entity.IssueLabel;
import com.promanage.entity.WorkflowStatus;
import com.promanage.entity.Project;
import com.promanage.entity.User;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.stream.Collectors;

@Component
public class IssueMapperImpl implements IssueMapper {

    @Override
    public IssueResponse toResponse(Issue issue) {
        if (issue == null) {
            return null;
        }

        return IssueResponse.builder()
            .id(issue.getId())
            .key(issue.getKey())
            .issueNumber(issue.getIssueNumber())
            .title(issue.getTitle())
            .description(issue.getDescription())
            .type(issue.getType())
            .priority(issue.getPriority())
            .status(toStatusResponse(issue.getStatus()))
            .reporter(toUserSummary(issue.getReporter()))
            .assignee(toUserSummary(issue.getAssignee()))
            .parent(toIssueSummary(issue.getParent()))
            .epic(toIssueSummary(issue.getEpic()))
            .project(toProjectSummary(issue.getProject()))
            .storyPoints(issue.getStoryPoints())
            .dueDate(issue.getDueDate())
            .startDate(issue.getStartDate())
            .environment(issue.getEnvironment())
            .resolution(issue.getResolution())
            .resolvedAt(issue.getResolvedAt())
            .labels(toLabelResponseList(issue.getLabels()))
            .commentCount(issue.getComments() != null ? issue.getComments().size() : 0)
            .attachmentCount(issue.getAttachments() != null ? issue.getAttachments().size() : 0)
            .watcherCount(issue.getWatchers() != null ? issue.getWatchers().size() : 0)
            .createdAt(issue.getCreatedAt())
            .updatedAt(issue.getUpdatedAt())
            .build();
    }

    private StatusResponse toStatusResponse(WorkflowStatus status) {
        if (status == null) {
            return null;
        }
        return StatusResponse.builder()
            .id(status.getId())
            .name(status.getName())
            .color(status.getColor())
            .category(status.getCategory() != null ? status.getCategory().name() : null)
            .build();
    }

    private UserSummary toUserSummary(User user) {
        if (user == null) {
            return null;
        }
        return UserSummary.builder()
            .id(user.getId())
            .email(user.getEmail())
            .username(user.getUsername())
            .fullName(user.getFullName())
            .avatarUrl(user.getAvatarUrl())
            .build();
    }

    private IssueSummary toIssueSummary(Issue issue) {
        if (issue == null) {
            return null;
        }
        return IssueSummary.builder()
            .id(issue.getId())
            .key(issue.getKey())
            .title(issue.getTitle())
            .type(issue.getType())
            .priority(issue.getPriority())
            .build();
    }

    private ProjectSummary toProjectSummary(Project project) {
        if (project == null) {
            return null;
        }
        return ProjectSummary.builder()
            .id(project.getId())
            .key(project.getKey())
            .name(project.getName())
            .build();
    }

    private java.util.List<LabelResponse> toLabelResponseList(Collection<IssueLabel> labels) {
        if (labels == null || labels.isEmpty()) {
            return java.util.List.of();
        }
        return labels.stream()
            .map(this::toLabelResponse)
            .collect(Collectors.toList());
    }

    private LabelResponse toLabelResponse(IssueLabel label) {
        if (label == null) {
            return null;
        }
        return LabelResponse.builder()
            .id(label.getId())
            .name(label.getName())
            .color(label.getColor())
            .build();
    }
}
