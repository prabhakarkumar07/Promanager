package com.promanage.listener;

import com.promanage.config.kafka.KafkaConfig;
import com.promanage.event.IssueEvent;
import com.promanage.event.NotificationEvent;
import com.promanage.event.UserRegisteredEvent;
import com.promanage.service.EmailService;
import com.promanage.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class IssueEventListener {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @KafkaListener(topics = KafkaConfig.TOPIC_ISSUE_EVENTS,
                   groupId = "notification-group",
                   containerFactory = "kafkaListenerContainerFactory")
    public void handleIssueEvent(IssueEvent event) {
        try {
            log.debug("Processing issue event: {} for issue {}", event.getEventType(), event.getIssueId());

            switch (event.getEventType()) {
                case "CREATED"      -> handleCreated(event);
                case "UPDATED"      -> handleUpdated(event);
                case "TRANSITIONED" -> handleTransitioned(event);
                case "DELETED"      -> log.info("Issue deleted: {}", event.getIssueId());
                default             -> log.warn("Unknown event type: {}", event.getEventType());
            }
        } catch (Exception ex) {
            log.error("Error processing issue event {}: {}", event.getIssueId(), ex.getMessage(), ex);
            // Dead letter: re-throw for DLT handling
            throw ex;
        }
    }

    @KafkaListener(topics = KafkaConfig.TOPIC_EMAIL_SEND,
                   groupId = "email-group")
    public void handleEmailEvent(UserRegisteredEvent event) {
        try {
            emailService.sendWelcomeEmail(event.getEmail(), event.getFullName(), event.getTenantSlug());
        } catch (Exception ex) {
            log.error("Failed to send welcome email to {}: {}", event.getEmail(), ex.getMessage());
        }
    }

    // ── Handlers ─────────────────────────────────────────────────────────────

    private void handleCreated(IssueEvent event) {
        // Notify project members / watchers
        notificationService.notifyIssueCreated(event.getIssueId(), event.getTenantId(), event.getActorId());
    }

    private void handleUpdated(IssueEvent event) {
        // Notify assignee + watchers
        notificationService.notifyIssueUpdated(event.getIssueId(), event.getTenantId(), event.getActorId());
    }

    private void handleTransitioned(IssueEvent event) {
        // Notify reporter, assignee, watchers
        notificationService.notifyStatusChanged(
            event.getIssueId(), event.getTenantId(), event.getActorId(),
            event.getFromStatus(), event.getToStatus());
    }
}
