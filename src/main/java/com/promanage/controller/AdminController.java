package com.promanage.controller;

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
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "Tenant and system administration")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('SUPERADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final TenantService tenantService ;
    private final UserService userService  ;

    @GetMapping("/tenants")
    @Operation(summary = "List all tenants")
    public ResponseEntity<PagedResponse<TenantResponse>> listTenants(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(tenantService.list(page, size));
    }

    @PostMapping("/tenants")
    @Operation(summary = "Create tenant")
    public ResponseEntity<TenantResponse> createTenant(
            @Valid @RequestBody CreateTenantRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.create(req));
    }

    @PatchMapping("/tenants/{id}/deactivate")
    @Operation(summary = "Deactivate tenant")
    public ResponseEntity<Void> deactivateTenant(@PathVariable UUID id) {
        tenantService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/users/{id}/roles")
    @Operation(summary = "Update user roles")
    public ResponseEntity<UserResponse> updateRoles(
            @PathVariable UUID id,
            @RequestBody UpdateRolesRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(userService.updateRoles(
            id, UUID.fromString(principal.getTenantId()), req));
    }
}
