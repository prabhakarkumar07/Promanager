package com.promanage.repository;

import com.promanage.entity.Issue;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Dynamic query builder for issue filtering.
 * Usage: issueRepository.findAll(IssueSpecification.filter(params), pageable)
 */
public class IssueSpecification {

    public record IssueFilterParams(
        UUID tenantId,
        UUID projectId,
        UUID assigneeId,
        UUID reporterId,
        Issue.IssueType type,
        Issue.Priority priority,
        UUID statusId,
        Boolean archived,
        String titleContains
    ) {}

    public static Specification<Issue> filter(IssueFilterParams p) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Always enforce tenant isolation
            predicates.add(cb.equal(root.get("tenant").get("id"), p.tenantId()));

            if (p.projectId()     != null) predicates.add(cb.equal(root.get("project").get("id"), p.projectId()));
            if (p.assigneeId()    != null) predicates.add(cb.equal(root.get("assignee").get("id"), p.assigneeId()));
            if (p.reporterId()    != null) predicates.add(cb.equal(root.get("reporter").get("id"), p.reporterId()));
            if (p.type()          != null) predicates.add(cb.equal(root.get("type"), p.type()));
            if (p.priority()      != null) predicates.add(cb.equal(root.get("priority"), p.priority()));
            if (p.statusId()      != null) predicates.add(cb.equal(root.get("status").get("id"), p.statusId()));
            if (p.archived()      != null) predicates.add(cb.equal(root.get("archived"), p.archived()));
            else predicates.add(cb.isFalse(root.get("archived")));  // default: exclude archived

            if (p.titleContains() != null && !p.titleContains().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")),
                    "%" + p.titleContains().toLowerCase() + "%"));
            }

            // Avoid N+1 on list queries
            if (query.getResultType() != Long.class) {
                root.fetch("reporter", JoinType.LEFT);
                root.fetch("assignee", JoinType.LEFT);
                root.fetch("status", JoinType.LEFT);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
