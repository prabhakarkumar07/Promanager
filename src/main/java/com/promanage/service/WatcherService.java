package com.promanage.service;

import com.promanage.dto.response.UserSummary;

import java.util.List;
import java.util.UUID;

public interface WatcherService {
    List<UserSummary> list(UUID issueId, UUID tenantId);
    List<UserSummary> watch(UUID issueId, UUID tenantId, UUID userId, UUID actorId);
    void unwatch(UUID issueId, UUID tenantId, UUID userId, UUID actorId);
}
