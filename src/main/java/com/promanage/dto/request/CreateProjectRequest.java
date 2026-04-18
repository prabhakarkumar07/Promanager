package com.promanage.dto.request;

import com.promanage.entity.Project;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CreateProjectRequest {
    @NotBlank @Size(min = 2, max = 10)
    @Pattern(regexp = "^[A-Z0-9]+$", message = "Key must be uppercase alphanumeric") String key;
    @NotBlank @Size(max = 255) String name;
    @Size(max = 5000) String description;
    @NotNull Project.Visibility visibility;
    UUID defaultAssigneeId;
}
