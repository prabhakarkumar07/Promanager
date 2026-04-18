package com.promanage.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class RegisterRequest {
    @NotBlank @Size(max = 63)  String tenantSlug;
    @NotBlank @Email @Size(max = 320) String email;
    @NotBlank @Size(min = 3, max = 50)
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$") String username;
    @NotBlank @Size(min = 8, max = 128) String password;
    @Size(max = 255) String fullName;
}
