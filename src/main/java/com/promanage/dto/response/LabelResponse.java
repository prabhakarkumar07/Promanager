package com.promanage.dto.response;

import lombok.*;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class LabelResponse {
    UUID id;
    String name;
    String color;
}

