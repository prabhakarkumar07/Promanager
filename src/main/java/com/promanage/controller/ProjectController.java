package com.promanage.controller;

import com.promanage.dto.request.*;
import com.promanage.dto.response.*;
import com.promanage.filter.AppUserPrincipal;
import com.promanage.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Projects", description = "Project management")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    // =========================
    // CREATE PROJECT
    // =========================
    @PostMapping
    @Operation(summary = "Create project")
    @PreAuthorize("hasAuthority('project:create')")
    public ResponseEntity<ProjectResponse> create(
            @Valid @RequestBody CreateProjectRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        UUID userId = UUID.fromString(principal.getUserId());

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(projectService.create(req, userId));
    }

    // =========================
    // LIST PROJECTS
    // =========================
    @GetMapping
    @Operation(summary = "List projects")
    public ResponseEntity<PagedResponse<ProjectResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean myProjects,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        UUID tenantId = UUID.fromString(principal.getTenantId());
        UUID userId   = UUID.fromString(principal.getUserId());

        // ✅ Safe search handling
        String safeSearch = (search != null && !search.isBlank())
                ? search.trim()
                : null;

        return ResponseEntity.ok(
            myProjects
                ? projectService.listByMember(tenantId, userId, page, size)
                : projectService.list(tenantId, safeSearch, page, size)
        );
    }

    // =========================
    // GET PROJECT BY ID
    // =========================
    @GetMapping("/{id}")
    @Operation(summary = "Get project")
    public ResponseEntity<ProjectResponse> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        UUID tenantId = UUID.fromString(principal.getTenantId());

        return ResponseEntity.ok(
            projectService.getById(id, tenantId)
        );
    }

    @GetMapping("/{id}/statuses")
    @Operation(summary = "List project workflow statuses")
    public ResponseEntity<java.util.List<StatusResponse>> statuses(
            @PathVariable UUID id,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        UUID tenantId = UUID.fromString(principal.getTenantId());

        return ResponseEntity.ok(
            projectService.listStatuses(id, tenantId)
        );
    }

    // =========================
    // UPDATE PROJECT
    // =========================
    @PutMapping("/{id}")
    @Operation(summary = "Update project")
    @PreAuthorize("hasAuthority('project:manage')")
    public ResponseEntity<ProjectResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProjectRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        UUID tenantId = UUID.fromString(principal.getTenantId());

        return ResponseEntity.ok(
            projectService.update(id, tenantId, req)
        );
    }

    // =========================
    // ARCHIVE PROJECT
    // =========================
    @DeleteMapping("/{id}")
    @Operation(summary = "Archive project")
    @PreAuthorize("hasAuthority('project:admin')")
    public ResponseEntity<Void> archive(
            @PathVariable UUID id,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        UUID tenantId = UUID.fromString(principal.getTenantId());

        projectService.archive(id, tenantId);

        return ResponseEntity.noContent().build();
    }

    // =========================
    // ADD MEMBER
    // =========================
    @PostMapping("/{id}/members")
    @Operation(summary = "Add project member")
    @PreAuthorize("hasAuthority('project:manage')")
    public ResponseEntity<ProjectMemberResponse> addMember(
            @PathVariable UUID id,
            @Valid @RequestBody AddMemberRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        UUID tenantId = UUID.fromString(principal.getTenantId());
        UUID userId   = UUID.fromString(principal.getUserId());

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(projectService.addMember(id, tenantId, req, userId));
    }

    // =========================
    // REMOVE MEMBER
    // =========================
    @DeleteMapping("/{id}/members/{userId}")
    @Operation(summary = "Remove project member")
    @PreAuthorize("hasAuthority('project:manage')")
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        UUID tenantId = UUID.fromString(principal.getTenantId());

        projectService.removeMember(id, tenantId, userId);

        return ResponseEntity.noContent().build();
    }
}
