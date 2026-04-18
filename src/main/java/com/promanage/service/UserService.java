package com.promanage.service;

import com.promanage.dto.request.UpdateRolesRequest;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.UserResponse;
import com.promanage.dto.response.UserSummary;
import com.promanage.entity.User;
import java.util.UUID;

public interface UserService {
    UserResponse getById(UUID id, UUID tenantId);
    PagedResponse<UserResponse> list(UUID tenantId, int page, int size);
    UserResponse updateRoles(UUID id, UUID tenantId, UpdateRolesRequest req);
    void deactivate(UUID id, UUID tenantId);
    UserSummary toSummary(User u);
}
