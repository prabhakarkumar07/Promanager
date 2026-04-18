package com.promanage.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class LoginRequest {
    @NotBlank String tenantSlug;
    @NotBlank String emailOrUsername;
    @NotBlank String password;
}
