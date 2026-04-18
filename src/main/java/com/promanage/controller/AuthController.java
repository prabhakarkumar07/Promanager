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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Register, login, token management")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register new user")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    @PostMapping("/login")
    @Operation(summary = "Login and obtain tokens")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    @GetMapping("/oauth/github/authorize-url")
    @Operation(summary = "Build GitHub OAuth authorization URL")
    public ResponseEntity<OAuthUrlResponse> githubAuthorizeUrl(
            @RequestParam String tenantSlug,
            @RequestParam String redirectUri,
            @RequestParam(required = false) String state) {
        return ResponseEntity.ok(authService.githubAuthorizeUrl(tenantSlug, redirectUri, state));
    }

    @PostMapping("/oauth/github")
    @Operation(summary = "Login with GitHub OAuth code")
    public ResponseEntity<AuthResponse> githubLogin(@Valid @RequestBody GithubOAuthRequest req) {
        return ResponseEntity.ok(authService.githubLogin(req));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<TokenRefreshResponse> refresh(@Valid @RequestBody RefreshTokenRequest req) {
        return ResponseEntity.ok(authService.refresh(req));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest req) {
        authService.logout(req.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Revoke all sessions")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> logoutAll(@AuthenticationPrincipal AppUserPrincipal principal) {
        authService.logoutAll(UUID.fromString(principal.getUserId()));
        return ResponseEntity.noContent().build();
    }
}
