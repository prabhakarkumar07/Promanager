package com.promanage.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class TransitionIssueRequest {
    @NotNull UUID statusId;
    String comment;  // Optional comment on transition
}

