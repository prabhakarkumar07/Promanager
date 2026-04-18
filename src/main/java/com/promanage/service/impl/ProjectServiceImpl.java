package com.promanage.service.impl;

import com.promanage.config.cache.CacheConfig;
import com.promanage.dto.request.AddMemberRequest;
import com.promanage.dto.request.CreateProjectRequest;
import com.promanage.dto.request.UpdateProjectRequest;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.ProjectMemberResponse;
import com.promanage.dto.response.ProjectResponse;
import com.promanage.dto.response.StatusResponse;
import com.promanage.dto.response.UserSummary;
import com.promanage.entity.Project;
import com.promanage.entity.ProjectMember;
import com.promanage.entity.User;
import com.promanage.entity.Workflow;
import com.promanage.entity.WorkflowStatus;
import com.promanage.exception.BusinessException;
import com.promanage.exception.DuplicateResourceException;
import com.promanage.exception.ResourceNotFoundException;
import com.promanage.repository.ProjectRepository;
import com.promanage.repository.UserRepository;
import com.promanage.repository.WorkflowRepository;
import com.promanage.repository.WorkflowStatusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ProjectServiceImpl implements com.promanage.service.ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final WorkflowRepository workflowRepository;
    private final WorkflowStatusRepository workflowStatusRepository;
    private final ActivityLogServiceImpl activityLogService;

    public ProjectResponse create(CreateProjectRequest req, UUID ownerId) {
        // Load user to get tenant
        User owner = userRepository.findById(ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UUID tenantId = owner.getTenant().getId();

        if (projectRepository.existsByTenantIdAndKey(tenantId, req.getKey())) {
            throw new DuplicateResourceException("Project key '" + req.getKey() + "' already exists");
        }

        Project project = Project.builder()
            .tenant(owner.getTenant())
            .key(req.getKey().toUpperCase())
            .name(req.getName())
            .description(req.getDescription())
            .visibility(req.getVisibility())
            .owner(owner)
            .build();

        if (req.getDefaultAssigneeId() != null) {
            project.setDefaultAssignee(userRepository.getReferenceById(req.getDefaultAssigneeId()));
        }

        // Auto-add owner as OWNER member
        ProjectMember ownerMember = ProjectMember.builder()
            .project(project)
            .user(owner)
            .role(ProjectMember.ProjectRole.OWNER)
            .addedBy(ownerId)
            .build();
        project.getMembers().add(ownerMember);

        project = projectRepository.save(project);
        activityLogService.log(tenantId, "PROJECT", project.getId(), ownerId, "CREATED", null, null, null);

        log.info("Project created: {} [{}] by {}", project.getName(), project.getKey(), ownerId);
        return toResponse(project);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.CACHE_PROJECTS, key = "#tenantId + ':' + #id")
    public ProjectResponse getById(UUID id, UUID tenantId) {
        return projectRepository.findByIdAndTenantId(id, tenantId)
            .map(this::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProjectResponse> list(UUID tenantId, String search, int page, int size) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100),
            Sort.by(Sort.Direction.DESC, "createdAt"));
        String safeSearch = search != null && !search.isBlank() ? search.trim() : null;
        Page<Project> result = safeSearch == null
            ? projectRepository.findActiveByTenant(tenantId, pageable)
            : projectRepository.searchByName(tenantId, safeSearch, pageable);
        return buildPage(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProjectResponse> listByMember(UUID tenantId, UUID userId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100));
        Page<Project> result = projectRepository.findByMember(tenantId, userId, pageable);
        return buildPage(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public List<StatusResponse> listStatuses(UUID projectId, UUID tenantId) {
        projectRepository.findByIdAndTenantId(projectId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        Workflow workflow = workflowRepository.findByTenantIdAndProjectId(tenantId, projectId)
            .or(() -> workflowRepository.findFirstByTenantIdAndProjectIdIsNullOrderByCreatedAtAsc(tenantId))
            .orElseThrow(() -> new ResourceNotFoundException("Workflow not found"));

        return workflowStatusRepository.findByWorkflowIdOrderByPosition(workflow.getId()).stream()
            .map(this::toStatusResponse)
            .toList();
    }

    @CacheEvict(value = CacheConfig.CACHE_PROJECTS, key = "#tenantId + ':' + #id")
    @PreAuthorize("hasAuthority('project:manage')")
    public ProjectResponse update(UUID id, UUID tenantId, UpdateProjectRequest req) {
        Project project = projectRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        if (req.getName() != null)        project.setName(req.getName());
        if (req.getDescription() != null) project.setDescription(req.getDescription());
        if (req.getVisibility() != null)  project.setVisibility(req.getVisibility());
        if (req.getDefaultAssigneeId() != null) {
            project.setDefaultAssignee(userRepository.getReferenceById(req.getDefaultAssigneeId()));
        }

        return toResponse(projectRepository.save(project));
    }

    @CacheEvict(value = CacheConfig.CACHE_PROJECTS, key = "#tenantId + ':' + #id")
    @PreAuthorize("hasAuthority('project:admin')")
    public void archive(UUID id, UUID tenantId) {
        Project project = projectRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        project.setArchived(true);
        projectRepository.save(project);
        log.info("Project archived: {}", id);
    }

    // ── Members ──────────────────────────────────────────────────────────────

    @CacheEvict(value = CacheConfig.CACHE_PROJECTS, key = "#tenantId + ':' + #projectId")
    public ProjectMemberResponse addMember(UUID projectId, UUID tenantId, AddMemberRequest req, UUID actorId) {
        Project project = projectRepository.findByIdAndTenantId(projectId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        User user = userRepository.findByIdAndTenantId(req.getUserId(), tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean alreadyMember = project.getMembers().stream()
            .anyMatch(m -> m.getUser().getId().equals(req.getUserId()));
        if (alreadyMember) throw new DuplicateResourceException("User is already a member");

        ProjectMember member = ProjectMember.builder()
            .project(project)
            .user(user)
            .role(req.getRole())
            .addedBy(actorId)
            .build();
        project.getMembers().add(member);
        projectRepository.save(project);

        activityLogService.log(tenantId, "PROJECT", projectId, actorId,
            "MEMBER_ADDED", "userId", null, req.getUserId().toString());

        return toMemberResponse(member);
    }

    @CacheEvict(value = CacheConfig.CACHE_PROJECTS, key = "#tenantId + ':' + #projectId")
    public void removeMember(UUID projectId, UUID tenantId, UUID userId) {
        Project project = projectRepository.findByIdAndTenantId(projectId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        ProjectMember member = project.getMembers().stream()
            .filter(m -> m.getUser().getId().equals(userId))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("User is not a member"));

        if (member.getRole() == ProjectMember.ProjectRole.OWNER) {
            throw new BusinessException("Cannot remove project owner");
        }

        project.getMembers().remove(member);
        projectRepository.save(project);
    }

    // ── Mappers ──────────────────────────────────────────────────────────────

    private ProjectResponse toResponse(Project p) {
        return ProjectResponse.builder()
            .id(p.getId())
            .key(p.getKey())
            .name(p.getName())
            .description(p.getDescription())
            .avatarUrl(p.getAvatarUrl())
            .visibility(p.getVisibility() != null ? p.getVisibility().name() : Project.Visibility.PRIVATE.name())
            .owner(toUserSummary(p.getOwner()))
            .archived(p.isArchived())
            .memberCount(p.getMembers() != null ? p.getMembers().size() : 0)
            .createdAt(p.getCreatedAt())
            .updatedAt(p.getUpdatedAt())
            .build();
    }

    private ProjectMemberResponse toMemberResponse(ProjectMember m) {
        return ProjectMemberResponse.builder()
            .user(toUserSummary(m.getUser()))
            .role(m.getRole())
            .addedAt(m.getAddedAt())
            .build();
    }

    private UserSummary toUserSummary(User u) {
        if (u == null) return null;
        return UserSummary.builder()
            .id(u.getId())
            .email(u.getEmail())
            .username(u.getUsername())
            .fullName(u.getFullName())
            .avatarUrl(u.getAvatarUrl())
            .build();
    }

    private StatusResponse toStatusResponse(WorkflowStatus status) {
        return StatusResponse.builder()
            .id(status.getId())
            .name(status.getName())
            .color(status.getColor())
            .category(status.getCategory() != null ? status.getCategory().name() : null)
            .build();
    }

    private <T> PagedResponse<T> buildPage(Page<T> page) {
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
