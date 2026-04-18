package com.promanage.dto.response;

import lombok.*;

import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class WorkflowResponse {
    UUID id;
    String name;
    String description;
    List<StatusResponse> statuses;
    List<TransitionResponse> transitions;
}
