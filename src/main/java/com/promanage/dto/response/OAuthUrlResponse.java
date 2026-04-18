package com.promanage.dto.response;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class OAuthUrlResponse {
    String url;
    boolean configured;
}
