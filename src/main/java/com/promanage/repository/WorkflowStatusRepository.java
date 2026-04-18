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
public interface WorkflowStatusRepository extends JpaRepository<WorkflowStatus, UUID> {

    List<WorkflowStatus> findByWorkflowIdOrderByPosition(UUID workflowId);

    Optional<WorkflowStatus> findByWorkflowIdAndInitialTrue(UUID workflowId);
}

// ─── ActivityLogRepository ───────────────────────────────────────────────────
