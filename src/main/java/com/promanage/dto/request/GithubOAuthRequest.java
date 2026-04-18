package com.promanage.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class GithubOAuthRequest {
    @NotBlank String tenantSlug;
    @NotBlank String code;
    @NotBlank String redirectUri;
}
