package com.promanage.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreateCommentRequest {
    @NotBlank @Size(max = 50000) String body;
    @Builder.Default String bodyFormat = "MARKDOWN";
    UUID parentId;
}
