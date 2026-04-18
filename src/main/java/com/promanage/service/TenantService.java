package com.promanage.service;

import com.promanage.dto.request.CreateTenantRequest;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.TenantResponse;
import java.util.UUID;

public interface TenantService {
    PagedResponse<TenantResponse> list(int page, int size);
    TenantResponse create(CreateTenantRequest req);
    void deactivate(UUID id);
}
