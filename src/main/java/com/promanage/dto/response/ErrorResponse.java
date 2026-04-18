package com.promanage.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ErrorResponse {
    int status;
    String error;
    String message;
    String path;
    Instant timestamp;
    List<FieldError> fieldErrors;
}

