package com.promanage.service;

import com.promanage.dto.response.NotificationResponse;
import com.promanage.dto.response.PagedResponse;
import java.util.UUID;

public interface NotificationService {
    PagedResponse<NotificationResponse> list(UUID userId, int page, int size, boolean unreadOnly);
    int markAllRead(UUID userId);
    long unreadCount(UUID userId);
    void notifyIssueCreated(UUID issueId, UUID tenantId, UUID actorId);
    void notifyIssueUpdated(UUID issueId, UUID tenantId, UUID actorId);
    void notifyStatusChanged(UUID issueId, UUID tenantId, UUID actorId,
                             String fromStatus, String toStatus);
    void notifyMention(UUID issueId, UUID tenantId, UUID actorId, UUID mentionedUserId);
}
