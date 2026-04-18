package com.promanage.controller;

import com.promanage.config.tenant.TenantContext;
import com.promanage.dto.request.*;
import com.promanage.dto.response.*;
import com.promanage.entity.Issue;
import com.promanage.filter.AppUserPrincipal;
import com.promanage.service.*;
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
@RequestMapping("/api/v1/issues")
@Tag(name = "Issues", description = "Issue tracking")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class IssueController {

    private final IssueService issueService;

    @PostMapping
    @Operation(summary = "Create issue")
    public ResponseEntity<IssueResponse> create(
            @Valid @RequestBody CreateIssueRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(issueService.create(req, UUID.fromString(principal.getUserId())));
    }

    @GetMapping("/key/{key}")
    @Operation(summary = "Get issue by key (e.g. PROJ-42)")
    public ResponseEntity<IssueResponse> getByKey(@PathVariable String key) {
        return ResponseEntity.ok(issueService.getByKey(key));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get issue by ID")
    public ResponseEntity<IssueResponse> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(
            issueService.getById(id, UUID.fromString(principal.getTenantId())));
    }

    @GetMapping("/me")
    @Operation(summary = "List issues assigned to the current user")
    public ResponseEntity<PagedResponse<IssueResponse>> myWork(
            @RequestParam(defaultValue = "true") boolean openOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "dueDate") String sort,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(issueService.listAssignedToMe(
            UUID.fromString(principal.getUserId()), openOnly, page, size, sort));
    }

    @GetMapping
    @Operation(summary = "List issues")
    public ResponseEntity<PagedResponse<IssueResponse>> list(
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) UUID assigneeId,
            @RequestParam(required = false) Issue.IssueType type,
            @RequestParam(required = false) Issue.Priority priority,
            @RequestParam(required = false) UUID statusId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "created") String sort) {
        return ResponseEntity.ok(issueService.list(
            projectId, assigneeId, type, priority, statusId, page, size, sort));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update issue")
    public ResponseEntity<IssueResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateIssueRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(issueService.update(
            id, UUID.fromString(principal.getTenantId()), req,
            UUID.fromString(principal.getUserId())));
    }

    @PostMapping("/{id}/transitions")
    @Operation(summary = "Transition issue status")
    public ResponseEntity<IssueResponse> transition(
            @PathVariable UUID id,
            @Valid @RequestBody TransitionIssueRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(issueService.transition(
            id, UUID.fromString(principal.getTenantId()), req,
            UUID.fromString(principal.getUserId())));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Archive (soft-delete) issue")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        issueService.delete(id, UUID.fromString(principal.getTenantId()),
            UUID.fromString(principal.getUserId()));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    @Operation(summary = "Full-text search issues")
    public ResponseEntity<PagedResponse<IssueResponse>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(issueService.search(q, page, size));
    }
}

// ─── UserController ──────────────────────────────────────────────────────────
