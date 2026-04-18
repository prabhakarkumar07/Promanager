package com.promanage.controller;

import com.promanage.dto.request.CreateSprintRequest;
import com.promanage.dto.response.IssueResponse;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.SprintResponse;
import com.promanage.filter.AppUserPrincipal;
import com.promanage.service.SprintService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Sprints", description = "Backlog and sprint planning")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class SprintController {

    private final SprintService sprintService;

    @GetMapping("/projects/{projectId}/sprints")
    @Operation(summary = "List project sprints")
    public ResponseEntity<PagedResponse<SprintResponse>> list(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(sprintService.list(projectId, UUID.fromString(principal.getTenantId()), page, size));
    }

    @GetMapping("/projects/{projectId}/backlog")
    @Operation(summary = "List project backlog issues")
    public ResponseEntity<PagedResponse<IssueResponse>> backlog(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(sprintService.backlog(projectId, UUID.fromString(principal.getTenantId()), page, size));
    }

    @PostMapping("/projects/{projectId}/sprints")
    @Operation(summary = "Create sprint")
    public ResponseEntity<SprintResponse> create(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateSprintRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sprintService.create(
            projectId, UUID.fromString(principal.getTenantId()), UUID.fromString(principal.getUserId()), req));
    }

    @GetMapping("/sprints/{sprintId}/issues")
    @Operation(summary = "List sprint issues")
    public ResponseEntity<List<IssueResponse>> issues(
            @PathVariable UUID sprintId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(sprintService.issues(sprintId, UUID.fromString(principal.getTenantId())));
    }

    @PostMapping("/sprints/{sprintId}/start")
    @Operation(summary = "Start sprint")
    public ResponseEntity<SprintResponse> start(
            @PathVariable UUID sprintId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(sprintService.start(
            sprintId, UUID.fromString(principal.getTenantId()), UUID.fromString(principal.getUserId())));
    }

    @PostMapping("/sprints/{sprintId}/complete")
    @Operation(summary = "Complete sprint")
    public ResponseEntity<SprintResponse> complete(
            @PathVariable UUID sprintId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(sprintService.complete(
            sprintId, UUID.fromString(principal.getTenantId()), UUID.fromString(principal.getUserId())));
    }

    @PostMapping("/sprints/{sprintId}/issues/{issueId}")
    @Operation(summary = "Add issue to sprint")
    public ResponseEntity<SprintResponse> addIssue(
            @PathVariable UUID sprintId,
            @PathVariable UUID issueId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(sprintService.addIssue(
            sprintId, issueId, UUID.fromString(principal.getTenantId()), UUID.fromString(principal.getUserId())));
    }

    @DeleteMapping("/sprints/{sprintId}/issues/{issueId}")
    @Operation(summary = "Remove issue from sprint")
    public ResponseEntity<Void> removeIssue(
            @PathVariable UUID sprintId,
            @PathVariable UUID issueId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        sprintService.removeIssue(sprintId, issueId, UUID.fromString(principal.getTenantId()), UUID.fromString(principal.getUserId()));
        return ResponseEntity.noContent().build();
    }
}
