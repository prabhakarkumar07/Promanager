package com.promanage.dto.request;

import com.promanage.entity.ProjectMember;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AddMemberRequest {
    @NotNull UUID userId;
    @NotNull ProjectMember.ProjectRole role;
}

