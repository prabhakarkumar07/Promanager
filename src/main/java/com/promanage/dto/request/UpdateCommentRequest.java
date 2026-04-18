package com.promanage.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class UpdateCommentRequest {
    @NotBlank @Size(max = 50000) String body;
}
