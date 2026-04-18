package com.promanage.service;

import com.promanage.dto.request.CreateCommentRequest;
import com.promanage.dto.request.UpdateCommentRequest;
import com.promanage.dto.response.CommentResponse;
import com.promanage.dto.response.PagedResponse;

import java.util.UUID;

public interface CommentService {
    PagedResponse<CommentResponse> listByIssue(UUID issueId, UUID tenantId, int page, int size);
    CommentResponse create(UUID issueId, UUID tenantId, UUID actorId, CreateCommentRequest req);
    CommentResponse update(UUID commentId, UUID tenantId, UUID actorId, UpdateCommentRequest req);
    void delete(UUID commentId, UUID tenantId, UUID actorId);
}
