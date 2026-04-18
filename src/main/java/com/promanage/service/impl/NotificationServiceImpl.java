package com.promanage.service.impl;

import com.promanage.config.kafka.KafkaConfig;
import com.promanage.dto.response.NotificationResponse;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.UserSummary;
import com.promanage.entity.*;
import com.promanage.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationServiceImpl implements com.promanage.service.NotificationService {

	private final NotificationRepository notificationRepository;
	private final IssueRepository issueRepository;
	private final UserRepository userRepository;
	private final TenantRepository tenantRepository;
	private final KafkaTemplate<String, Object> kafkaTemplate;

	@Transactional(readOnly = true)
	public PagedResponse<NotificationResponse> list(UUID userId, int page, int size, boolean unreadOnly) {
		PageRequest pageable = PageRequest.of(page, Math.min(size, 50), Sort.by(Sort.Direction.DESC, "createdAt"));

		Page<Notification> result = unreadOnly
				? notificationRepository.findByRecipientIdAndReadFalseOrderByCreatedAtDesc(userId, pageable)
				: notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId, pageable);

		return PagedResponse.<NotificationResponse>builder().content(result.map(this::toResponse).getContent())
				.page(result.getNumber()).size(result.getSize()).totalElements(result.getTotalElements())
				.totalPages(result.getTotalPages()).last(result.isLast()).build();
	}

	public int markAllRead(UUID userId) {
		return notificationRepository.markAllRead(userId);
	}

	@Transactional(readOnly = true)
	public long unreadCount(UUID userId) {
		return notificationRepository.countByRecipientIdAndReadFalse(userId);
	}

	// ── Internal notification creators (called from listeners) ───────────────

	@Async
	public void notifyIssueCreated(UUID issueId, UUID tenantId, UUID actorId) {
		issueRepository.findById(issueId).ifPresent(issue -> {
			// Notify assignee if different from reporter
			if (issue.getAssignee() != null && !issue.getAssignee().getId().equals(actorId)) {
				save(tenantId, issue.getAssignee().getId(), actorId, "ISSUE_ASSIGNED", "ISSUE", issueId,
						"Issue assigned to you", issue.getKey() + ": " + issue.getTitle());
			}
			// Notify project watchers via Kafka
			kafkaTemplate.send(KafkaConfig.TOPIC_NOTIFICATION_SEND, issueId.toString(), "ISSUE_CREATED:" + issueId);
		});
	}

	@Async
	public void notifyIssueUpdated(UUID issueId, UUID tenantId, UUID actorId) {
		issueRepository.findById(issueId).ifPresent(issue -> issue.getWatchers().forEach(watcher -> {
			if (!watcher.getId().equals(actorId)) {
				save(tenantId, watcher.getId(), actorId, "ISSUE_UPDATED", "ISSUE", issueId,
						"Issue updated: " + issue.getKey(), issue.getTitle());
			}
		}));
	}

	@Async
	public void notifyStatusChanged(UUID issueId, UUID tenantId, UUID actorId, String fromStatus, String toStatus) {
		issueRepository.findById(issueId).ifPresent(issue -> {
			String body = issue.getKey() + " moved from " + fromStatus + " → " + toStatus;

			// Notify reporter
			if (!issue.getReporter().getId().equals(actorId)) {
				save(tenantId, issue.getReporter().getId(), actorId, "STATUS_CHANGED", "ISSUE", issueId,
						"Status updated", body);
			}
			// Notify assignee
			if (issue.getAssignee() != null && !issue.getAssignee().getId().equals(actorId)) {
				save(tenantId, issue.getAssignee().getId(), actorId, "STATUS_CHANGED", "ISSUE", issueId,
						"Status updated", body);
			}
		});
	}

	@Async
	public void notifyMention(UUID issueId, UUID tenantId, UUID actorId, UUID mentionedUserId) {
		if (mentionedUserId.equals(actorId)) {
			return;
		}
		issueRepository.findById(issueId).ifPresent(issue ->
			save(tenantId, mentionedUserId, actorId, "MENTION", "ISSUE", issueId,
				"You were mentioned", issue.getKey() + ": " + issue.getTitle()));
	}

	// ── Helper ───────────────────────────────────────────────────────────────

	private void save(UUID tenantId, UUID recipientId, UUID actorId, String type, String entityType, UUID entityId,
			String title, String body) {

		Notification n = Notification.builder().tenant(tenantRepository.getReferenceById(tenantId))
				.recipient(userRepository.getReferenceById(recipientId))
				.actor(actorId != null ? userRepository.getReferenceById(actorId) : null).type(type)
				.entityType(entityType).entityId(entityId).title(title).body(body).build();

		notificationRepository.save(n);
	}

	private NotificationResponse toResponse(Notification n) {
		return NotificationResponse.builder().id(n.getId()).type(n.getType())
				.actor(n.getActor() != null
						? UserSummary.builder().id(n.getActor().getId()).username(n.getActor().getUsername())
								.fullName(n.getActor().getFullName()).avatarUrl(n.getActor().getAvatarUrl()).build()
						: null)
				.title(n.getTitle()).body(n.getBody()).read(n.isRead()).readAt(n.getReadAt())
				.entityType(n.getEntityType()).entityId(n.getEntityId()).createdAt(n.getCreatedAt()).build();
	}

	private Tenant tenantRef(UUID id) {
		Tenant t = new Tenant();
		return t;
	}

	private User userRef(UUID id) {
		User u = new User();
		return u;
	}
}
