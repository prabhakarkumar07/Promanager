package com.promanage.dto.response;

import lombok.Builder;
import lombok.Getter;
import java.time.Instant;
import java.util.UUID;


@Builder
@Getter
public class TenantResponse {
    private UUID id;
    private String slug;
    private String name;
    private boolean active;
    private Instant createdAt;
}
