package com.promanage.dto.response;

import lombok.*;

import java.util.Set;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class UserSummary {
    UUID id;
    String email;
    String username;
    String fullName;
    String avatarUrl;
    Set<RoleSummary> roles;
}
