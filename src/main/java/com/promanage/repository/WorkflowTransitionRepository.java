package com.promanage.repository;

import com.promanage.entity.WorkflowTransition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface WorkflowTransitionRepository extends JpaRepository<WorkflowTransition, UUID> {
    @Query("SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END FROM WorkflowTransition t WHERE t.workflow.id = :workflowId AND ( (:fromStatusId IS NULL AND t.fromStatus IS NULL) OR t.fromStatus.id = :fromStatusId ) AND t.toStatus.id = :toStatusId")
    boolean isValidTransition(@Param("workflowId") UUID workflowId, @Param("fromStatusId") UUID fromStatusId, @Param("toStatusId") UUID toStatusId);

    long countByWorkflowId(UUID workflowId);
}
