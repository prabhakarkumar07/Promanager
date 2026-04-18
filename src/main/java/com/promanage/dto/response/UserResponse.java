package com.promanage.dto.response;

import com.promanage.entity.Issue;
import com.promanage.entity.ProjectMember;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class UserResponse {
    UUID id;
    String email;
    String username;
    String fullName;
    String avatarUrl;
    String timezone;
    String locale;
    boolean active;
    boolean emailVerified;
    Instant lastLoginAt;
    List<RoleSummary> roles;
    Instant createdAt;
}
