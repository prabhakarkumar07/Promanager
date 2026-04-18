package com.promanage.filter;

import com.promanage.config.tenant.TenantAwarePrincipal;

public class AppUserPrincipal implements TenantAwarePrincipal {
    private final String userId;
    private final String tenantId;

    public AppUserPrincipal(String userId, String tenantId) {
        this.userId = userId;
        this.tenantId = tenantId;
    }

    @Override
    public String getUserId() {
        return userId;
    }

    @Override
    public String getTenantId() {
        return tenantId;
    }
}
