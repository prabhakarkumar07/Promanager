package com.promanage.dto.response;

import lombok.*;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ProjectSummary {
    UUID id;
    String key;
    String name;
}
