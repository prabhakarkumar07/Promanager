package com.promanage.filter;

import com.promanage.entity.Role;
import com.promanage.repository.UserRepository;
import com.promanage.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            if (jwtUtil.isValid(token)) {
                Claims claims = jwtUtil.validateAndExtract(token);
                String userId = claims.getSubject();
                String tenantId = claims.get("tenantId", String.class);
                String role = claims.get("role", String.class);

                AppUserPrincipal principal = new AppUserPrincipal(userId, tenantId);
                List<SimpleGrantedAuthority> authorities = authoritiesFor(userId, tenantId, role);

                UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, token, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }

    private List<SimpleGrantedAuthority> authoritiesFor(String userId, String tenantId, String tokenRole) {
        Set<String> authorityNames = new HashSet<>();
        String fallbackRole = tokenRole != null ? tokenRole : "USER";
        authorityNames.add("ROLE_" + fallbackRole);
        addDefaultPermissions(fallbackRole, authorityNames);

        userRepository.findWithRolesAndPermissions(UUID.fromString(userId), UUID.fromString(tenantId)).ifPresent(user -> {
            for (Role role : user.getRoles()) {
                authorityNames.add("ROLE_" + role.getName());
                addDefaultPermissions(role.getName(), authorityNames);
                role.getPermissions().forEach(permission -> authorityNames.add(permission.getName()));
            }
        });

        return authorityNames.stream()
            .map(SimpleGrantedAuthority::new)
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    private void addDefaultPermissions(String role, Set<String> authorityNames) {
        switch (role) {
            case "SUPERADMIN" -> authorityNames.addAll(List.of(
                "admin:global", "admin:tenant", "user:manage",
                "project:read", "project:create", "project:manage", "project:admin",
                "issue:read", "issue:create", "issue:update", "issue:delete", "issue:assign", "issue:transition",
                "comment:create", "comment:update_own", "comment:delete_own", "comment:moderate",
                "attachment:upload", "attachment:delete",
                "sprint:manage", "workflow:manage"));
            case "ADMIN", "OWNER" -> authorityNames.addAll(List.of(
                "admin:tenant", "user:manage",
                "project:read", "project:create", "project:manage", "project:admin",
                "issue:read", "issue:create", "issue:update", "issue:delete", "issue:assign", "issue:transition",
                "comment:create", "comment:update_own", "comment:delete_own", "comment:moderate",
                "attachment:upload", "attachment:delete",
                "sprint:manage", "workflow:manage"));
            case "MEMBER" -> authorityNames.addAll(List.of(
                "project:read", "project:create",
                "issue:read", "issue:create", "issue:update", "issue:transition",
                "comment:create", "comment:update_own", "comment:delete_own",
                "attachment:upload"));
            default -> {
            }
        }
    }
}
