package com.promanage.service.impl;

import com.promanage.dto.request.CreateSprintRequest;
import com.promanage.dto.response.IssueResponse;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.SprintResponse;
import com.promanage.entity.Issue;
import com.promanage.entity.Project;
import com.promanage.entity.Sprint;
import com.promanage.exception.BusinessException;
import com.promanage.exception.ResourceNotFoundException;
import com.promanage.repository.IssueRepository;
import com.promanage.repository.ProjectRepository;
import com.promanage.repository.SprintRepository;
import com.promanage.service.SprintService;
import com.promanage.util.IssueMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SprintServiceImpl implements SprintService {

    private final SprintRepository sprintRepository;
    private final ProjectRepository projectRepository;
    private final IssueRepository issueRepository;
    private final ActivityLogServiceImpl activityLogService;
    private final IssueMapper issueMapper;

    @Transactional(readOnly = true)
    public PagedResponse<SprintResponse> list(UUID projectId, UUID tenantId, int page, int size) {
        Page<Sprint> result = sprintRepository.findByProjectIdAndTenantIdOrderByCreatedAtDesc(
            projectId, tenantId, PageRequest.of(page, Math.min(size, 50)));
        return toPage(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<IssueResponse> backlog(UUID projectId, UUID tenantId, int page, int size) {
        projectRepository.findByIdAndTenantId(projectId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        Page<Issue> result = sprintRepository.findBacklogIssues(
            tenantId, projectId, PageRequest.of(page, Math.min(size, 100)));
        return toPage(result.map(issueMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> issues(UUID sprintId, UUID tenantId) {
        return sprintRepository.findSprintIssues(sprintId, tenantId).stream()
            .map(issueMapper::toResponse)
            .toList();
    }

    @PreAuthorize("hasAuthority('sprint:manage')")
    public SprintResponse create(UUID projectId, UUID tenantId, UUID actorId, CreateSprintRequest req) {
        Project project = projectRepository.findByIdAndTenantId(projectId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        Sprint sprint = Sprint.builder()
            .tenant(project.getTenant())
            .project(project)
            .name(req.getName())
            .goal(req.getGoal())
            .startDate(req.getStartDate())
            .endDate(req.getEndDate())
            .build();

        sprint = sprintRepository.save(sprint);
        activityLogService.log(tenantId, "SPRINT", sprint.getId(), actorId, "CREATED", null, null, null);
        return toResponse(sprint);
    }

    @PreAuthorize("hasAuthority('sprint:manage')")
    public SprintResponse start(UUID sprintId, UUID tenantId, UUID actorId) {
        Sprint sprint = findSprint(sprintId, tenantId);
        if (sprint.getStatus() != Sprint.SprintStatus.PLANNED) {
            throw new BusinessException("Only planned sprints can be started");
        }
        sprint.setStatus(Sprint.SprintStatus.ACTIVE);
        if (sprint.getStartDate() == null) sprint.setStartDate(LocalDate.now());
        sprint = sprintRepository.save(sprint);
        activityLogService.log(tenantId, "SPRINT", sprintId, actorId, "STARTED", null, null, null);
        return toResponse(sprint);
    }

    @PreAuthorize("hasAuthority('sprint:manage')")
    public SprintResponse complete(UUID sprintId, UUID tenantId, UUID actorId) {
        Sprint sprint = findSprint(sprintId, tenantId);
        if (sprint.getStatus() != Sprint.SprintStatus.ACTIVE) {
            throw new BusinessException("Only active sprints can be completed");
        }
        sprint.setStatus(Sprint.SprintStatus.COMPLETED);
        sprint.setCompletedAt(Instant.now());
        sprint = sprintRepository.save(sprint);
        activityLogService.log(tenantId, "SPRINT", sprintId, actorId, "COMPLETED", null, null, null);
        return toResponse(sprint);
    }

    @PreAuthorize("hasAuthority('sprint:manage')")
    public SprintResponse addIssue(UUID sprintId, UUID issueId, UUID tenantId, UUID actorId) {
        Sprint sprint = findSprint(sprintId, tenantId);
        if (sprint.getStatus() == Sprint.SprintStatus.COMPLETED) {
            throw new BusinessException("Cannot add issues to a completed sprint");
        }
        Issue issue = issueRepository.findByIdAndTenantId(issueId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));
        if (!issue.getProject().getId().equals(sprint.getProject().getId())) {
            throw new BusinessException("Issue must belong to the same project as the sprint");
        }
        sprint.getIssues().add(issue);
        sprint = sprintRepository.save(sprint);
        activityLogService.log(tenantId, "SPRINT", sprintId, actorId, "ISSUE_ADDED", "issueId", null, issueId.toString());
        return toResponse(sprint);
    }

    @PreAuthorize("hasAuthority('sprint:manage')")
    public void removeIssue(UUID sprintId, UUID issueId, UUID tenantId, UUID actorId) {
        Sprint sprint = findSprint(sprintId, tenantId);
        if (sprint.getStatus() == Sprint.SprintStatus.COMPLETED) {
            throw new BusinessException("Cannot remove issues from a completed sprint");
        }
        boolean removed = sprint.getIssues().removeIf(issue -> issue.getId().equals(issueId));
        if (removed) {
            sprintRepository.save(sprint);
            activityLogService.log(tenantId, "SPRINT", sprintId, actorId, "ISSUE_REMOVED", "issueId", issueId.toString(), null);
        }
    }

    private Sprint findSprint(UUID sprintId, UUID tenantId) {
        return sprintRepository.findByIdAndTenantId(sprintId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Sprint not found"));
    }

    private SprintResponse toResponse(Sprint sprint) {
        return SprintResponse.builder()
            .id(sprint.getId())
            .projectId(sprint.getProject().getId())
            .name(sprint.getName())
            .goal(sprint.getGoal())
            .status(sprint.getStatus())
            .startDate(sprint.getStartDate())
            .endDate(sprint.getEndDate())
            .completedAt(sprint.getCompletedAt())
            .issueCount(sprint.getIssues() != null ? sprint.getIssues().size() : 0)
            .totalStoryPoints(totalStoryPoints(sprint))
            .createdAt(sprint.getCreatedAt())
            .build();
    }

    private BigDecimal totalStoryPoints(Sprint sprint) {
        if (sprint.getIssues() == null) return BigDecimal.ZERO;
        return sprint.getIssues().stream()
            .map(Issue::getStoryPoints)
            .filter(points -> points != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private <T> PagedResponse<T> toPage(Page<T> page) {
        return PagedResponse.<T>builder()
            .content(page.getContent())
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .last(page.isLast())
            .build();
    }
}
