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
public interface IssueRepository extends JpaRepository<Issue, UUID>, JpaSpecificationExecutor<Issue> {

    Optional<Issue> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Issue> findByTenantIdAndKey(UUID tenantId, String key);

    @Query("""
        SELECT i FROM Issue i
        WHERE i.tenant.id = :tenantId
          AND i.project.id = :projectId
          AND i.archived = false
        """)
    Page<Issue> findByProject(@Param("tenantId") UUID tenantId,
                              @Param("projectId") UUID projectId,
                              Pageable pageable);

    @Query("""
        SELECT i FROM Issue i
        WHERE i.tenant.id = :tenantId
          AND i.assignee.id = :userId
          AND i.archived = false
        ORDER BY i.updatedAt DESC
        """)
    Page<Issue> findByAssignee(@Param("tenantId") UUID tenantId,
                               @Param("userId") UUID userId,
                               Pageable pageable);

    @Query("""
        SELECT i FROM Issue i
        LEFT JOIN i.status s
        WHERE i.tenant.id = :tenantId
          AND i.assignee.id = :userId
          AND i.archived = false
          AND (:openOnly = false OR s.category <> com.promanage.entity.WorkflowStatus.StatusCategory.DONE)
        """)
    Page<Issue> findAssignedWork(@Param("tenantId") UUID tenantId,
                                 @Param("userId") UUID userId,
                                 @Param("openOnly") boolean openOnly,
                                 Pageable pageable);

    @Query(value = """
        SELECT * FROM issues
        WHERE tenant_id = :tenantId
          AND archived = false
          AND search_vector @@ plainto_tsquery('english', :query)
        ORDER BY ts_rank(search_vector, plainto_tsquery('english', :query)) DESC
        """, nativeQuery = true)
    Page<Issue> fullTextSearch(@Param("tenantId") UUID tenantId,
                               @Param("query") String query,
                               Pageable pageable);

    @Query("SELECT COALESCE(MAX(i.issueNumber), 0) FROM Issue i WHERE i.project.id = :projectId")
    Long maxIssueNumber(@Param("projectId") UUID projectId);

    @Modifying
    @Query("UPDATE Issue i SET i.status = :status WHERE i.id = :id AND i.tenant.id = :tenantId")
    int updateStatus(@Param("id") UUID id,
                     @Param("tenantId") UUID tenantId,
                     @Param("status") WorkflowStatus status);

    long countByProjectIdAndArchivedFalse(UUID projectId);
}

// ─── CommentRepository ───────────────────────────────────────────────────────
