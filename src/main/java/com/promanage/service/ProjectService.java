package com.promanage.service;

import com.promanage.dto.request.AddMemberRequest;
import com.promanage.dto.request.CreateProjectRequest;
import com.promanage.dto.request.UpdateProjectRequest;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.ProjectMemberResponse;
import com.promanage.dto.response.ProjectResponse;
import com.promanage.dto.response.StatusResponse;
import java.util.List;
import java.util.UUID;

public interface ProjectService {
    ProjectResponse create(CreateProjectRequest req, UUID ownerId);
    ProjectResponse getById(UUID id, UUID tenantId);
    PagedResponse<ProjectResponse> list(UUID tenantId, String search, int page, int size);
    PagedResponse<ProjectResponse> listByMember(UUID tenantId, UUID userId, int page, int size);
    List<StatusResponse> listStatuses(UUID projectId, UUID tenantId);
    ProjectResponse update(UUID id, UUID tenantId, UpdateProjectRequest req);
    void archive(UUID id, UUID tenantId);
    ProjectMemberResponse addMember(UUID projectId, UUID tenantId, AddMemberRequest req, UUID actorId);
    void removeMember(UUID projectId, UUID tenantId, UUID userId);
}
