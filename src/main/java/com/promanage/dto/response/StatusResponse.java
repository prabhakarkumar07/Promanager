package com.promanage.dto.response;

import lombok.*;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class StatusResponse {
    UUID id;
    String name;
    String color;
    String category;
}
