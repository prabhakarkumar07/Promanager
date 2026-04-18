package com.promanage.config.tenant;

public interface TenantAwarePrincipal {
    String getTenantId();
    String getUserId();
}
