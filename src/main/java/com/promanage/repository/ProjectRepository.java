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
public interface ProjectRepository extends JpaRepository<Project, UUID> {

    Optional<Project> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Project> findByTenantIdAndKey(UUID tenantId, String key);

    @Query("""
        SELECT p FROM Project p
        WHERE p.tenant.id = :tenantId
          AND p.archived = false
        """)
    Page<Project> findActiveByTenant(@Param("tenantId") UUID tenantId, Pageable pageable);

    @Query("""
        SELECT p FROM Project p
        WHERE p.tenant.id = :tenantId
          AND p.archived = false
          AND LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
        """)
    Page<Project> searchByName(@Param("tenantId") UUID tenantId,
                               @Param("search") String search,
                               Pageable pageable);

    @Query("""
        SELECT p FROM Project p
        JOIN p.members m
        WHERE p.tenant.id = :tenantId
          AND m.user.id = :userId
          AND p.archived = false
        """)
    Page<Project> findByMember(@Param("tenantId") UUID tenantId,
                               @Param("userId") UUID userId,
                               Pageable pageable);

    boolean existsByTenantIdAndKey(UUID tenantId, String key);
}

// ─── IssueRepository ─────────────────────────────────────────────────────────
