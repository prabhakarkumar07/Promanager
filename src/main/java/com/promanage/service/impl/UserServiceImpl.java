package com.promanage.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promanage.config.cache.CacheConfig;
import com.promanage.dto.request.UpdateRolesRequest;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.RoleSummary;
import com.promanage.dto.response.UserResponse;
import com.promanage.dto.response.UserSummary;
import com.promanage.entity.Role;
import com.promanage.entity.User;
import com.promanage.exception.ResourceNotFoundException;
import com.promanage.repository.RoleRepository;
import com.promanage.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements com.promanage.service.UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    // 👉 Only needed if cache returns LinkedHashMap (safety fallback)
    private final ObjectMapper objectMapper;

    // =========================
    // GET USER (CACHE FIXED)
    // =========================
    @Cacheable(
        value = CacheConfig.CACHE_USERS,
        key = "T(java.lang.String).format('%s:%s', #tenantId, #id)"
    )
    public UserResponse getById(UUID id, UUID tenantId) {

        User user = userRepository.findWithRoles(id, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));

        UserResponse response = toResponse(user);

        return response;
    }

    // =========================
    // LIST USERS
    // =========================
    public PagedResponse<UserResponse> list(UUID tenantId, int page, int size) {

        PageRequest pageable = PageRequest.of(
            page,
            Math.min(size, 100),
            Sort.by("fullName").ascending()
        );

        Page<User> result = userRepository.findAllByTenantId(tenantId, pageable);

        return PagedResponse.<UserResponse>builder()
            .content(result.map(this::toResponse).getContent())
            .page(result.getNumber())
            .size(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .last(result.isLast())
            .build();
    }

    // =========================
    // UPDATE ROLES
    // =========================
    @Transactional
    @CacheEvict(value = CacheConfig.CACHE_USERS, allEntries = true)
    public UserResponse updateRoles(UUID id, UUID tenantId, UpdateRolesRequest req) {

        User user = userRepository.findWithRoles(id, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Set<Role> newRoles = req.getRoleIds().stream()
            .map(roleId -> roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleId)))
            .collect(Collectors.toSet());

        user.getRoles().clear();
        user.getRoles().addAll(newRoles);

        user = userRepository.save(user);

        log.info("Roles updated for user {} in tenant {}", id, tenantId);

        return toResponse(user);
    }

    // =========================
    // DEACTIVATE USER
    // =========================
    @Transactional
    @CacheEvict(value = CacheConfig.CACHE_USERS, allEntries = true)
    public void deactivate(UUID id, UUID tenantId) {

        User user = userRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setActive(false);

        userRepository.save(user);

        log.info("User deactivated: {} in tenant {}", id, tenantId);
    }

    // =========================
    // MAPPERS
    // =========================

    private UserResponse toResponse(User u) {

        List<RoleSummary> roles = u.getRoles().stream()
            .map(r -> RoleSummary.builder()
                .id(r.getId())
                .name(r.getName())
                .permissions(
                    r.getPermissions().stream()
                        .map(p -> p.getName())
                        .collect(Collectors.toSet())
                )
                .build())
            .toList();

        return UserResponse.builder()
            .id(u.getId())
            .email(u.getEmail())
            .username(u.getUsername())
            .fullName(u.getFullName())
            .avatarUrl(u.getAvatarUrl())
            .timezone(u.getTimezone())
            .locale(u.getLocale())
            .active(u.isActive())
            .emailVerified(u.isEmailVerified())
            .lastLoginAt(u.getLastLoginAt())
            .roles(roles)
            .createdAt(u.getCreatedAt())
            .build();
    }

    public UserSummary toSummary(User u) {
        return UserSummary.builder()
            .id(u.getId())
            .email(u.getEmail())
            .username(u.getUsername())
            .fullName(u.getFullName())
            .avatarUrl(u.getAvatarUrl())
            .build();
    }
}