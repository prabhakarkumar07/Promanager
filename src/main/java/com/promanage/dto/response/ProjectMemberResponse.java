package com.promanage.dto.response;

import com.promanage.entity.ProjectMember;
import lombok.*;

import java.time.Instant;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ProjectMemberResponse {
    UserSummary user;
    ProjectMember.ProjectRole role;
    Instant addedAt;
}

