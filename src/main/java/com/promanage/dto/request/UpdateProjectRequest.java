package com.promanage.dto.request;

import com.promanage.entity.Project;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class UpdateProjectRequest {
    @Size(max = 255) String name;
    @Size(max = 5000) String description;
    Project.Visibility visibility;
    UUID defaultAssigneeId;
}
