package com.promanage.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreateSprintRequest {
    @NotBlank @Size(max = 255)
    String name;

    @Size(max = 5000)
    String goal;

    LocalDate startDate;
    LocalDate endDate;
}
