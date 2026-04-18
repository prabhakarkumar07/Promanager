package com.promanage.repository;

import com.promanage.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ActivityLogRepository extends JpaRepository<ActivityLog, UUID> {

    Page<ActivityLog> findByTenantIdAndEntityTypeAndEntityId(
        UUID tenantId, String entityType, UUID entityId, Pageable pageable);

    @Query("""
        SELECT a FROM ActivityLog a
        WHERE a.tenant.id = :tenantId
          AND a.entityType = :entityType
          AND a.entityId = :entityId
        ORDER BY a.createdAt DESC
        """)
    List<ActivityLog> findRecentActivity(@Param("tenantId") UUID tenantId,
                                         @Param("entityType") String entityType,
                                         @Param("entityId") UUID entityId);
}

// ─── NotificationRepository ──────────────────────────────────────────────────
