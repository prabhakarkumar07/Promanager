package com.promanage.service;

import java.util.UUID;

public interface ActivityLogService {
    void log(UUID tenantId, String entityType, UUID entityId,
             UUID actorId, String action,
             String fieldName, String oldValue, String newValue);
}
