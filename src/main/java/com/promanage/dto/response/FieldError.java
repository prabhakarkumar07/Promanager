package com.promanage.dto.response;

import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class FieldError {
    private String field;
    private String message;
    private Object rejectedValue;
}
