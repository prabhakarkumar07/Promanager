package com.promanage.service.impl;

import com.promanage.config.kafka.KafkaConfig;
import com.promanage.entity.ActivityLog;
import com.promanage.entity.Tenant;
import com.promanage.entity.User;
import com.promanage.repository.ActivityLogRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityLogServiceImpl implements com.promanage.service.ActivityLogService {

    private final ActivityLogRepository activityLogRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final EntityManager entityManager;

    /**
     * Async + separate transaction so audit never blocks main flow.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(UUID tenantId, String entityType, UUID entityId,
                    UUID actorId, String action,
                    String fieldName, String oldValue, String newValue) {
        try {
            ActivityLog entry = ActivityLog.builder()
                .tenant(tenantRef(tenantId))
                .entityType(entityType)
                .entityId(entityId)
                .actor(actorId != null ? actorRef(actorId) : null)
                .action(action)
                .fieldName(fieldName)
                .oldValue(oldValue)
                .newValue(newValue)
                .build();

            activityLogRepository.save(entry);

            // Also publish to Kafka for downstream consumers (search index, webhooks)
            kafkaTemplate.send(KafkaConfig.TOPIC_AUDIT_EVENTS,
                entityId.toString(), auditEvent(entry, tenantId, actorId));

        } catch (Exception ex) {
            // Audit failure must NOT affect business ops
            log.error("Audit log failed for entity {} action {}: {}", entityId, action, ex.getMessage());
        }
    }

    private Tenant tenantRef(UUID tenantId) {
        return entityManager.getReference(Tenant.class, tenantId);
    }

    private User actorRef(UUID actorId) {
        return entityManager.getReference(User.class, actorId);
    }

    private Map<String, Object> auditEvent(ActivityLog entry, UUID tenantId, UUID actorId) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("id", entry.getId());
        event.put("tenantId", tenantId);
        event.put("entityType", entry.getEntityType());
        event.put("entityId", entry.getEntityId());
        event.put("actorId", actorId);
        event.put("action", entry.getAction());
        event.put("fieldName", entry.getFieldName());
        event.put("oldValue", entry.getOldValue());
        event.put("newValue", entry.getNewValue());
        event.put("createdAt", entry.getCreatedAt() != null ? entry.getCreatedAt() : Instant.now());
        return event;
    }
}
