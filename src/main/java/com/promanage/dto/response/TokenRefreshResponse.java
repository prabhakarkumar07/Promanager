package com.promanage.dto.response;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class TokenRefreshResponse {
    String accessToken;
    String refreshToken;
    long expiresIn;
    UserSummary user;
}
