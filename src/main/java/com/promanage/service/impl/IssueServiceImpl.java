package com.promanage.service.impl;

import com.promanage.config.cache.CacheConfig;
import com.promanage.config.kafka.KafkaConfig;
import com.promanage.config.tenant.TenantContext;
import com.promanage.dto.request.CreateIssueRequest;
import com.promanage.dto.request.TransitionIssueRequest;
import com.promanage.dto.request.UpdateIssueRequest;
import com.promanage.dto.response.IssueResponse;
import com.promanage.dto.response.PagedResponse;
import com.promanage.entity.*;
import com.promanage.event.IssueEvent;
import com.promanage.exception.*;
import com.promanage.repository.*;
import com.promanage.util.IssueMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class IssueServiceImpl implements com.promanage.service.IssueService {

    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final WorkflowStatusRepository statusRepository;
    private final WorkflowRepository workflowRepository;
    private final WorkflowTransitionRepository transitionRepository;
    private final ActivityLogServiceImpl activityLogService;
    private final IssueMapper issueMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @PreAuthorize("hasAuthority('issue:create')")
    public IssueResponse create(CreateIssueRequest req, UUID actorId) {
        UUID tenantId = uuid(TenantContext.getTenantId());

        Project project = projectRepository.findByIdAndTenantId(req.getProjectId(), tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        if (project.isArchived()) throw new BusinessException("Cannot create issue in archived project");

        // Sequential issue number per project (pessimistic lock via DB sequence)
        long nextNumber = issueRepository.maxIssueNumber(project.getId()) + 1;
        String issueKey  = project.getKey() + "-" + nextNumber;

        Issue issue = Issue.builder()
            .tenant(project.getTenant())
            .project(project)
            .issueNumber(nextNumber)
            .key(issueKey)
            .title(req.getTitle())
            .description(req.getDescription())
            .type(req.getType())
            .priority(req.getPriority() != null ? req.getPriority() : Issue.Priority.MEDIUM)
            .reporter(userRepository.getReferenceById(actorId))
            .build();

        if (req.getAssigneeId() != null) {
            issue.setAssignee(userRepository.getReferenceById(req.getAssigneeId()));
        }
        if (req.getParentId() != null) {
            issue.setParent(issueRepository.getReferenceById(req.getParentId()));
        }
        if (req.getEpicId() != null) {
            issue.setEpic(issueRepository.getReferenceById(req.getEpicId()));
        }
        if (req.getStatusId() != null) {
            issue.setStatus(statusRepository.getReferenceById(req.getStatusId()));
        } else {
            // Default: first status in project workflow
            workflowDefaultStatus(project).ifPresent(issue::setStatus);
        }
        issue.setStoryPoints(req.getStoryPoints());
        issue.setDueDate(req.getDueDate());
        issue.setStartDate(req.getStartDate());

        issue = issueRepository.save(issue);

        activityLogService.log(tenantId, "ISSUE", issue.getId(), actorId, "CREATED", null, null, null);

        kafkaTemplate.send(KafkaConfig.TOPIC_ISSUE_EVENTS, issue.getId().toString(),
            IssueEvent.created(issue.getId(), tenantId, actorId));

        log.info("Issue created: {} by {}", issueKey, actorId);
        return issueMapper.toResponse(issue);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.CACHE_ISSUES, key = "#tenantId + ':' + #id")
    public IssueResponse getById(UUID id, UUID tenantId) {
        return issueRepository.findByIdAndTenantId(id, tenantId)
            .map(issueMapper::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found: " + id));
    }

    @Transactional(readOnly = true)
    public IssueResponse getByKey(String key) {
        UUID tenantId = uuid(TenantContext.getTenantId());
        return issueRepository.findByTenantIdAndKey(tenantId, key.toUpperCase())
            .map(issueMapper::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found: " + key));
    }

    @Transactional(readOnly = true)
    public PagedResponse<IssueResponse> list(UUID projectId, UUID assigneeId, Issue.IssueType type,
                                             Issue.Priority priority, UUID statusId, int page, int size, String sort) {
        UUID tenantId = uuid(TenantContext.getTenantId());
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), parseSort(sort));
        IssueSpecification.IssueFilterParams params = new IssueSpecification.IssueFilterParams(
            tenantId, projectId, assigneeId, null, type, priority, statusId, false, null);
        Page<Issue> result = issueRepository.findAll(IssueSpecification.filter(params), pageable);
        return toPagedResponse(result.map(issueMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<IssueResponse> listAssignedToMe(UUID userId, boolean openOnly, int page, int size, String sort) {
        UUID tenantId = uuid(TenantContext.getTenantId());
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), parseSort(sort));
        Page<Issue> result = issueRepository.findAssignedWork(tenantId, userId, openOnly, pageable);
        return toPagedResponse(result.map(issueMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<IssueResponse> listByProject(UUID projectId, int page, int size, String sort) {
        UUID tenantId = uuid(TenantContext.getTenantId());
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), parseSort(sort));
        Page<Issue> result = issueRepository.findByProject(tenantId, projectId, pageable);
        return toPagedResponse(result.map(issueMapper::toResponse));
    }

    @CacheEvict(value = CacheConfig.CACHE_ISSUES, key = "#tenantId + ':' + #id")
    @PreAuthorize("hasAuthority('issue:update')")
    public IssueResponse update(UUID id, UUID tenantId, UpdateIssueRequest req, UUID actorId) {
        Issue issue = issueRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));

        // Track field changes for audit
        if (req.getTitle() != null && !req.getTitle().equals(issue.getTitle())) {
            activityLogService.log(tenantId, "ISSUE", id, actorId, "UPDATED", "title", issue.getTitle(), req.getTitle());
            issue.setTitle(req.getTitle());
        }
        if (req.getDescription() != null) issue.setDescription(req.getDescription());
        if (req.getPriority() != null) {
            activityLogService.log(tenantId, "ISSUE", id, actorId, "UPDATED", "priority",
                issue.getPriority().name(), req.getPriority().name());
            issue.setPriority(req.getPriority());
        }
        if (req.getAssigneeId() != null) {
            String oldAssignee = issue.getAssignee() != null ? issue.getAssignee().getId().toString() : null;
            issue.setAssignee(userRepository.getReferenceById(req.getAssigneeId()));
            activityLogService.log(tenantId, "ISSUE", id, actorId, "ASSIGNED", "assignee",
                oldAssignee, req.getAssigneeId().toString());
        }
        if (req.getStoryPoints() != null) issue.setStoryPoints(req.getStoryPoints());
        if (req.getDueDate() != null)     issue.setDueDate(req.getDueDate());
        if (req.getStartDate() != null)   issue.setStartDate(req.getStartDate());
        if (req.getEnvironment() != null) issue.setEnvironment(req.getEnvironment());
        if (req.getResolution() != null)  issue.setResolution(req.getResolution());

        issue = issueRepository.save(issue);
        kafkaTemplate.send(KafkaConfig.TOPIC_ISSUE_EVENTS, id.toString(),
            IssueEvent.updated(id, tenantId, actorId));

        return issueMapper.toResponse(issue);
    }

    @CacheEvict(value = CacheConfig.CACHE_ISSUES, key = "#tenantId + ':' + #id")
    @PreAuthorize("hasAuthority('issue:transition')")
    public IssueResponse transition(UUID id, UUID tenantId, TransitionIssueRequest req, UUID actorId) {
        Issue issue = issueRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));

        WorkflowStatus toStatus = statusRepository.findById(req.getStatusId())
            .orElseThrow(() -> new ResourceNotFoundException("Status not found"));

        // Validate transition exists in workflow
        UUID fromStatusId = issue.getStatus() != null ? issue.getStatus().getId() : null;
        boolean workflowHasRules = transitionRepository.countByWorkflowId(toStatus.getWorkflow().getId()) > 0;
        boolean validTransition = !workflowHasRules || transitionRepository.isValidTransition(
            toStatus.getWorkflow().getId(), fromStatusId, req.getStatusId());

        if (!validTransition) {
            throw new BusinessException("Invalid transition from current status to " + toStatus.getName());
        }

        String oldStatus = issue.getStatus() != null ? issue.getStatus().getName() : "none";
        issue.setStatus(toStatus);

        // Mark resolved if final status
        if (toStatus.isFinalStatus() && issue.getResolvedAt() == null) {
            issue.setResolvedAt(Instant.now());
        } else if (!toStatus.isFinalStatus()) {
            issue.setResolvedAt(null);
        }

        issue = issueRepository.save(issue);
        activityLogService.log(tenantId, "ISSUE", id, actorId, "STATUS_CHANGED", "status",
            oldStatus, toStatus.getName());

        // Optional comment on transition
        if (req.getComment() != null && !req.getComment().isBlank()) {
            // delegate to comment service
        }

        kafkaTemplate.send(KafkaConfig.TOPIC_ISSUE_EVENTS, id.toString(),
            IssueEvent.transitioned(id, tenantId, actorId, oldStatus, toStatus.getName()));

        return issueMapper.toResponse(issue);
    }

    @CacheEvict(value = CacheConfig.CACHE_ISSUES, key = "#tenantId + ':' + #id")
    @PreAuthorize("hasAuthority('issue:delete')")
    public void delete(UUID id, UUID tenantId, UUID actorId) {
        Issue issue = issueRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));
        issue.setArchived(true);  // Soft delete
        issueRepository.save(issue);
        activityLogService.log(tenantId, "ISSUE", id, actorId, "DELETED", null, null, null);
        log.info("Issue {} archived by {}", id, actorId);
    }

    @Transactional(readOnly = true)
    public PagedResponse<IssueResponse> search(String query, int page, int size) {
        UUID tenantId = uuid(TenantContext.getTenantId());
        Pageable pageable = PageRequest.of(page, Math.min(size, 50));
        Page<Issue> result = issueRepository.fullTextSearch(tenantId, query, pageable);
        return toPagedResponse(result.map(issueMapper::toResponse));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private java.util.Optional<WorkflowStatus> workflowDefaultStatus(Project project) {
        return workflowRepository.findByTenantIdAndProjectId(project.getTenant().getId(), project.getId())
            .or(() -> workflowRepository.findFirstByTenantIdAndProjectIdIsNullOrderByCreatedAtAsc(project.getTenant().getId()))
            .flatMap(workflow -> statusRepository.findByWorkflowIdAndInitialTrue(workflow.getId()));
    }

    private Sort parseSort(String sort) {
        if (sort == null) return Sort.by(Sort.Direction.DESC, "createdAt");
        return switch (sort) {
            case "priority"  -> Sort.by("priority");
            case "dueDate"   -> Sort.by("dueDate");
            case "updated"   -> Sort.by(Sort.Direction.DESC, "updatedAt");
            default          -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private <T> PagedResponse<T> toPagedResponse(Page<T> page) {
        return PagedResponse.<T>builder()
            .content(page.getContent())
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .last(page.isLast())
            .build();
    }

    private UUID uuid(String s) { return UUID.fromString(s); }
}
