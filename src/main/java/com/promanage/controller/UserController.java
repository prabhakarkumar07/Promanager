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
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "User profile management")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(
            userService.getById(UUID.fromString(principal.getUserId()),
                UUID.fromString(principal.getTenantId())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<UserResponse> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(
            userService.getById(id, UUID.fromString(principal.getTenantId())));
    }

    @GetMapping
    @Operation(summary = "List tenant users")
    public ResponseEntity<PagedResponse<UserResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(
            userService.list(UUID.fromString(principal.getTenantId()), page, size));
    }
}

// ─── NotificationController ──────────────────────────────────────────────────
