package com.promanage.dto.response;

import lombok.*;

import java.util.Set;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class RoleSummary {
    UUID id;
    String name;
    Set<String> permissions;
}
