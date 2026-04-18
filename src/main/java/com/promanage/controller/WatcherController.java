package com.promanage.controller;

import com.promanage.dto.response.UserSummary;
import com.promanage.filter.AppUserPrincipal;
import com.promanage.service.WatcherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/issues/{issueId}/watchers")
@Tag(name = "Watchers", description = "Issue watcher management")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class WatcherController {

    private final WatcherService watcherService;

    @GetMapping
    @Operation(summary = "List issue watchers")
    public ResponseEntity<List<UserSummary>> list(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(watcherService.list(issueId, UUID.fromString(principal.getTenantId())));
    }

    @PostMapping("/me")
    @Operation(summary = "Watch issue as current user")
    public ResponseEntity<List<UserSummary>> watchMe(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        UUID actorId = UUID.fromString(principal.getUserId());
        return ResponseEntity.ok(watcherService.watch(
            issueId, UUID.fromString(principal.getTenantId()), actorId, actorId));
    }

    @DeleteMapping("/me")
    @Operation(summary = "Stop watching issue as current user")
    public ResponseEntity<Void> unwatchMe(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        UUID actorId = UUID.fromString(principal.getUserId());
        watcherService.unwatch(issueId, UUID.fromString(principal.getTenantId()), actorId, actorId);
        return ResponseEntity.noContent().build();
    }
}
