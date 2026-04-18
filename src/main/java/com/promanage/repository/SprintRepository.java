package com.promanage.repository;

import com.promanage.entity.Issue;
import com.promanage.entity.Sprint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SprintRepository extends JpaRepository<Sprint, UUID> {

    Page<Sprint> findByProjectIdAndTenantIdOrderByCreatedAtDesc(UUID projectId, UUID tenantId, Pageable pageable);

    Optional<Sprint> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("""
        SELECT i FROM Issue i
        WHERE i.tenant.id = :tenantId
          AND i.project.id = :projectId
          AND i.archived = false
          AND i.id NOT IN (
              SELECT si.id FROM Sprint s JOIN s.issues si
              WHERE s.project.id = :projectId
                AND s.status <> com.promanage.entity.Sprint.SprintStatus.COMPLETED
          )
        ORDER BY i.createdAt ASC
        """)
    Page<Issue> findBacklogIssues(@Param("tenantId") UUID tenantId,
                                  @Param("projectId") UUID projectId,
                                  Pageable pageable);

    @Query("""
        SELECT i FROM Sprint s JOIN s.issues i
        WHERE s.id = :sprintId
          AND s.tenant.id = :tenantId
        ORDER BY i.createdAt ASC
        """)
    List<Issue> findSprintIssues(@Param("sprintId") UUID sprintId,
                                 @Param("tenantId") UUID tenantId);
}
