package com.promanage.service;

import com.promanage.dto.request.CreateSprintRequest;
import com.promanage.dto.response.IssueResponse;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.SprintResponse;

import java.util.List;
import java.util.UUID;

public interface SprintService {
    PagedResponse<SprintResponse> list(UUID projectId, UUID tenantId, int page, int size);
    PagedResponse<IssueResponse> backlog(UUID projectId, UUID tenantId, int page, int size);
    List<IssueResponse> issues(UUID sprintId, UUID tenantId);
    SprintResponse create(UUID projectId, UUID tenantId, UUID actorId, CreateSprintRequest req);
    SprintResponse start(UUID sprintId, UUID tenantId, UUID actorId);
    SprintResponse complete(UUID sprintId, UUID tenantId, UUID actorId);
    SprintResponse addIssue(UUID sprintId, UUID issueId, UUID tenantId, UUID actorId);
    void removeIssue(UUID sprintId, UUID issueId, UUID tenantId, UUID actorId);
}
