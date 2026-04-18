package com.promanage.dto.response;

import lombok.*;

import java.util.UUID;

@Getter @Builder
public class TransitionResponse {
    UUID id;
    StatusResponse fromStatus;
    StatusResponse toStatus;
    String name;
}
