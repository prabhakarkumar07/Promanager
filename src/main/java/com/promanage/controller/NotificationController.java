package com.promanage.controller;

import com.promanage.config.tenant.TenantContext;
import com.promanage.dto.request.*;
import com.promanage.dto.response.*;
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
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "List notifications")
    public ResponseEntity<PagedResponse<NotificationResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(notificationService.list(
            UUID.fromString(principal.getUserId()), page, size, unreadOnly));
    }

    @PostMapping("/mark-read")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal AppUserPrincipal principal) {
        notificationService.markAllRead(UUID.fromString(principal.getUserId()));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count")
    public ResponseEntity<Long> unreadCount(@AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(
            notificationService.unreadCount(UUID.fromString(principal.getUserId())));
    }
}

// ─── AdminController ─────────────────────────────────────────────────────────
