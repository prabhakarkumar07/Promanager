package com.promanage.dto.response;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class AuthResponse {
    String accessToken;
    String refreshToken;
    long expiresIn;
    UserSummary user;
}
