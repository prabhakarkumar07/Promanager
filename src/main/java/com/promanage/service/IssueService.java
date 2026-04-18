package com.promanage.service;

import com.promanage.dto.request.CreateIssueRequest;
import com.promanage.dto.request.TransitionIssueRequest;
import com.promanage.dto.request.UpdateIssueRequest;
import com.promanage.dto.response.IssueResponse;
import com.promanage.dto.response.PagedResponse;
import com.promanage.entity.Issue;
import java.util.UUID;

public interface IssueService {
    IssueResponse create(CreateIssueRequest req, UUID actorId);
    IssueResponse getById(UUID id, UUID tenantId);
    IssueResponse getByKey(String key);
    PagedResponse<IssueResponse> list(UUID projectId, UUID assigneeId, Issue.IssueType type,
                                      Issue.Priority priority, UUID statusId, int page, int size, String sort);
    PagedResponse<IssueResponse> listAssignedToMe(UUID userId, boolean openOnly, int page, int size, String sort);
    PagedResponse<IssueResponse> listByProject(UUID projectId, int page, int size, String sort);
    IssueResponse update(UUID id, UUID tenantId, UpdateIssueRequest req, UUID actorId);
    IssueResponse transition(UUID id, UUID tenantId, TransitionIssueRequest req, UUID actorId);
    void delete(UUID id, UUID tenantId, UUID actorId);
    PagedResponse<IssueResponse> search(String query, int page, int size);
}
