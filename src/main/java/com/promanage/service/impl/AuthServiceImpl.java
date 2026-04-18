package com.promanage.service.impl;

import com.promanage.config.kafka.KafkaConfig;
import com.promanage.dto.request.GithubOAuthRequest;
import com.promanage.dto.request.LoginRequest;
import com.promanage.dto.request.RefreshTokenRequest;
import com.promanage.dto.request.RegisterRequest;
import com.promanage.dto.response.AuthResponse;
import com.promanage.dto.response.OAuthUrlResponse;
import com.promanage.dto.response.TokenRefreshResponse;
import com.promanage.dto.response.UserSummary;
import com.promanage.entity.*;
import com.promanage.event.UserRegisteredEvent;
import com.promanage.exception.*;
import com.promanage.repository.*;
import com.promanage.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements com.promanage.service.AuthService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RoleRepository roleRepository;
    private final WorkflowRepository workflowRepository;
    private final WorkflowStatusRepository workflowStatusRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final RestClient restClient = RestClient.create();

    @Value("${app.oauth.github.client-id:}")
    private String githubClientId;

    @Value("${app.oauth.github.client-secret:}")
    private String githubClientSecret;

    public AuthResponse register(RegisterRequest req) {
        String tenantSlug = normalizeSlug(req.getTenantSlug());
        boolean createdTenant = tenantRepository.findBySlug(tenantSlug).isEmpty();
        Tenant tenant = tenantRepository.findBySlug(tenantSlug)
            .map(existing -> {
                if (!existing.isActive()) throw new TenantNotFoundException(tenantSlug);
                return existing;
            })
            .orElseGet(() -> createTenant(tenantSlug));

        String email = req.getEmail().trim().toLowerCase(Locale.ROOT);
        String username = normalizeUsername(req.getUsername());

        if (userRepository.existsByTenantIdAndEmail(tenant.getId(), email)) {
            throw new DuplicateResourceException("Email already registered");
        }
        if (userRepository.existsByTenantIdAndUsername(tenant.getId(), username)) {
            throw new DuplicateResourceException("Username already registered");
        }

        Role role = ensureRole(tenant, createdTenant ? "ADMIN" : "MEMBER");

        User user = User.builder()
            .tenant(tenant)
            .email(email)
            .username(username)
            .passwordHash(passwordEncoder.encode(req.getPassword()))
            .fullName(req.getFullName() != null ? req.getFullName().trim() : null)
            .emailVerified(false)
            .build();
        user.getRoles().add(role);
        user = userRepository.save(user);

        // Async email verification event
        kafkaTemplate.send(KafkaConfig.TOPIC_EMAIL_SEND,
            user.getId().toString(),
            new UserRegisteredEvent(user.getId(), user.getEmail(), user.getFullName(), tenant.getSlug()));

        log.info("User registered: {} in tenant {}", user.getEmail(), tenant.getSlug());
        return buildAuthResponse(user, tenant);
    }

    public AuthResponse login(LoginRequest req) {
        Tenant tenant = tenantRepository.findBySlug(req.getTenantSlug())
            .filter(Tenant::isActive)
            .orElseThrow(() -> new TenantNotFoundException(req.getTenantSlug()));

        User user = userRepository.findByTenantIdAndEmail(tenant.getId(), req.getEmailOrUsername().toLowerCase())
            .or(() -> userRepository.findByTenantIdAndUsername(tenant.getId(), req.getEmailOrUsername()))
            .filter(User::isActive)
            .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            log.warn("Failed login attempt for {} in tenant {}", req.getEmailOrUsername(), tenant.getSlug());
            throw new InvalidCredentialsException("Invalid credentials");
        }

        userRepository.updateLastLogin(user.getId());
        log.info("User logged in: {} in tenant {}", user.getEmail(), tenant.getSlug());
        return buildAuthResponse(user, tenant);
    }

    public OAuthUrlResponse githubAuthorizeUrl(String tenantSlug, String redirectUri, String state) {
        if (isBlank(githubClientId) || isBlank(githubClientSecret)) {
            return OAuthUrlResponse.builder().configured(false).url(null).build();
        }
        String safeState = state != null && !state.isBlank() ? state : UUID.randomUUID().toString();
        String url = "https://github.com/login/oauth/authorize"
            + "?client_id=" + encode(githubClientId)
            + "&redirect_uri=" + encode(redirectUri)
            + "&scope=" + encode("read:user user:email")
            + "&state=" + encode(safeState);
        return OAuthUrlResponse.builder().configured(true).url(url).build();
    }

    public AuthResponse githubLogin(GithubOAuthRequest req) {
        if (isBlank(githubClientId) || isBlank(githubClientSecret)) {
            throw new BusinessException("GitHub OAuth is not configured");
        }

        String tenantSlug = normalizeSlug(req.getTenantSlug());
        boolean createdTenant = tenantRepository.findBySlug(tenantSlug).isEmpty();
        Tenant tenant = tenantRepository.findBySlug(tenantSlug)
            .map(existing -> {
                if (!existing.isActive()) throw new TenantNotFoundException(tenantSlug);
                return existing;
            })
            .orElseGet(() -> createTenant(tenantSlug));

        String githubToken = exchangeGithubCode(req.getCode(), req.getRedirectUri());
        Map<String, Object> profile = fetchGithubProfile(githubToken);
        String email = fetchGithubEmail(githubToken, profile);
        String username = uniqueUsername(tenant.getId(), String.valueOf(profile.getOrDefault("login", "github-user")));
        String fullName = profile.get("name") != null ? String.valueOf(profile.get("name")) : username;
        String avatarUrl = profile.get("avatar_url") != null ? String.valueOf(profile.get("avatar_url")) : null;

        User user = userRepository.findByTenantIdAndEmail(tenant.getId(), email)
            .orElseGet(() -> {
                Role role = ensureRole(tenant, createdTenant ? "ADMIN" : "MEMBER");
                User created = User.builder()
                    .tenant(tenant)
                    .email(email)
                    .username(username)
                    .passwordHash(passwordEncoder.encode("oauth:" + UUID.randomUUID()))
                    .fullName(fullName)
                    .avatarUrl(avatarUrl)
                    .emailVerified(true)
                    .build();
                created.getRoles().add(role);
                return userRepository.save(created);
            });

        if (!user.isActive()) throw new InvalidCredentialsException("User account is inactive");
        if (avatarUrl != null && user.getAvatarUrl() == null) user.setAvatarUrl(avatarUrl);
        userRepository.updateLastLogin(user.getId());
        return buildAuthResponse(user, tenant);
    }

    public TokenRefreshResponse refresh(RefreshTokenRequest req) {
        String tokenHash = hashToken(req.getRefreshToken());

        RefreshToken stored = refreshTokenRepository.findByTokenHashAndRevokedFalse(tokenHash)
            .orElseThrow(() -> new InvalidTokenException("Invalid or revoked refresh token"));

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            stored.setRevoked(true);
            refreshTokenRepository.save(stored);
            throw new InvalidTokenException("Refresh token expired");
        }

        User user = stored.getUser();
        String primaryRole = user.getRoles().stream()
            .map(Role::getName)
            .findFirst()
            .orElse("MEMBER");

        String newAccessToken = jwtUtil.generateAccessToken(
            user.getId(), user.getTenant().getId(), user.getEmail(), primaryRole);

        return TokenRefreshResponse.builder()
            .accessToken(newAccessToken)
            .expiresIn(3600)
            .user(toUserSummary(user))
            .build();
    }

    public void logout(String refreshToken) {
        String tokenHash = hashToken(refreshToken);
        refreshTokenRepository.findByTokenHashAndRevokedFalse(tokenHash)
            .ifPresent(t -> {
                t.setRevoked(true);
                refreshTokenRepository.save(t);
            });
    }

    public void logoutAll(UUID userId) {
        refreshTokenRepository.revokeAllForUser(userId);
        log.info("All sessions revoked for user {}", userId);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user, Tenant tenant) {
        String primaryRole = user.getRoles().stream()
            .map(Role::getName)
            .findFirst()
            .orElse("MEMBER");

        String accessToken  = jwtUtil.generateAccessToken(user.getId(), tenant.getId(), user.getEmail(), primaryRole);
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), tenant.getId());

        // Persist hashed refresh token
        RefreshToken rt = RefreshToken.builder()
            .user(user)
            .tenant(tenant)
            .tokenHash(hashToken(refreshToken))
            .expiresAt(Instant.now().plusMillis(jwtUtil.getRefreshExpirationMs()))
            .build();
        refreshTokenRepository.save(rt);

        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .expiresIn(3600)
            .user(toUserSummary(user))
            .build();
    }

    private Tenant createTenant(String slug) {
        Tenant tenant = tenantRepository.save(Tenant.builder()
            .slug(slug)
            .name(toTenantName(slug))
            .plan(Tenant.TenantPlan.FREE)
            .build());
        ensureRole(tenant, "ADMIN");
        ensureRole(tenant, "MEMBER");
        ensureRole(tenant, "VIEWER");
        createDefaultWorkflow(tenant);
        return tenant;
    }

    private Role ensureRole(Tenant tenant, String name) {
        return roleRepository.findByTenantIdAndName(tenant.getId(), name)
            .orElseGet(() -> roleRepository.save(Role.builder()
                .tenant(tenant)
                .name(name)
                .systemRole(true)
                .build()));
    }

    private void createDefaultWorkflow(Tenant tenant) {
        if (!workflowRepository.findByTenantIdAndProjectIdIsNull(tenant.getId()).isEmpty()) return;
        Workflow workflow = workflowRepository.save(Workflow.builder()
            .tenant(tenant)
            .name("Default Workflow")
            .build());
        workflowStatusRepository.save(WorkflowStatus.builder()
            .workflow(workflow).name("To Do").color("#DFE1E6")
            .category(WorkflowStatus.StatusCategory.TODO).position(0).initial(true).build());
        workflowStatusRepository.save(WorkflowStatus.builder()
            .workflow(workflow).name("In Progress").color("#0052CC")
            .category(WorkflowStatus.StatusCategory.IN_PROGRESS).position(1).build());
        workflowStatusRepository.save(WorkflowStatus.builder()
            .workflow(workflow).name("Done").color("#00875A")
            .category(WorkflowStatus.StatusCategory.DONE).position(2).finalStatus(true).build());
    }

    private String exchangeGithubCode(String code, String redirectUri) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("client_id", githubClientId);
        body.put("client_secret", githubClientSecret);
        body.put("code", code);
        body.put("redirect_uri", redirectUri);

        Map response = restClient.post()
            .uri("https://github.com/login/oauth/access_token")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .body(Map.class);

        Object token = response != null ? response.get("access_token") : null;
        if (token == null) throw new InvalidCredentialsException("GitHub OAuth code exchange failed");
        return String.valueOf(token);
    }

    private Map<String, Object> fetchGithubProfile(String token) {
        Map response = restClient.get()
            .uri("https://api.github.com/user")
            .headers(headers -> headers.setBearerAuth(token))
            .retrieve()
            .body(Map.class);
        if (response == null || response.get("id") == null) {
            throw new InvalidCredentialsException("Unable to read GitHub profile");
        }
        return response;
    }

    private String fetchGithubEmail(String token, Map<String, Object> profile) {
        Object profileEmail = profile.get("email");
        if (profileEmail != null && !String.valueOf(profileEmail).isBlank()) {
            return String.valueOf(profileEmail).toLowerCase(Locale.ROOT);
        }

        List emails = restClient.get()
            .uri("https://api.github.com/user/emails")
            .headers(headers -> headers.setBearerAuth(token))
            .retrieve()
            .body(List.class);

        if (emails != null) {
            for (Object item : emails) {
                if (item instanceof Map<?, ?> emailRow
                    && Boolean.TRUE.equals(emailRow.get("primary"))
                    && Boolean.TRUE.equals(emailRow.get("verified"))
                    && emailRow.get("email") != null) {
                    return String.valueOf(emailRow.get("email")).toLowerCase(Locale.ROOT);
                }
            }
        }

        throw new InvalidCredentialsException("GitHub account needs a verified public or primary email");
    }

    private String uniqueUsername(UUID tenantId, String base) {
        String root = normalizeUsername(base.replaceAll("[^A-Za-z0-9_-]", "-"));
        if (root.length() < 3) root = "github-user";
        String candidate = root;
        int suffix = 1;
        while (userRepository.existsByTenantIdAndUsername(tenantId, candidate)) {
            candidate = root + suffix++;
        }
        return candidate;
    }

    private String normalizeSlug(String slug) {
        return slug.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private String toTenantName(String slug) {
        String[] parts = slug.split("[-_]+");
        StringBuilder name = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(part.substring(0, 1).toUpperCase(Locale.ROOT)).append(part.substring(1));
        }
        return !name.isEmpty() ? name.toString() : slug;
    }

    private UserSummary toUserSummary(User user) {
        return UserSummary.builder()
            .id(user.getId())
            .email(user.getEmail())
            .username(user.getUsername())
            .fullName(user.getFullName())
            .avatarUrl(user.getAvatarUrl())
            .roles(user.getRoles() != null ? user.getRoles().stream()
                .map(role -> com.promanage.dto.response.RoleSummary.builder()
                    .id(role.getId())
                    .name(role.getName())
                    .permissions(role.getPermissions() != null ? role.getPermissions().stream()
                        .map(Permission::getName)
                        .collect(Collectors.toSet()) : java.util.Set.of())
                    .build())
                .collect(Collectors.toSet()) : java.util.Set.of())
            .build();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String encode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("Token hashing failed", e);
        }
    }
}
