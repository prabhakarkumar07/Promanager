package com.promanage.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class RefreshTokenRequest {
    @NotBlank String refreshToken;
}

