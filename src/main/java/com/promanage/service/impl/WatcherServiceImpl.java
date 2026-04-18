package com.promanage.service.impl;

import com.promanage.dto.response.UserSummary;
import com.promanage.entity.Issue;
import com.promanage.entity.User;
import com.promanage.exception.ResourceNotFoundException;
import com.promanage.repository.IssueRepository;
import com.promanage.repository.UserRepository;
import com.promanage.service.WatcherService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class WatcherServiceImpl implements WatcherService {

    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final ActivityLogServiceImpl activityLogService;

    @Transactional(readOnly = true)
    public List<UserSummary> list(UUID issueId, UUID tenantId) {
        Issue issue = findIssue(issueId, tenantId);
        return toSummaries(issue);
    }

    @PreAuthorize("hasAuthority('issue:read')")
    public List<UserSummary> watch(UUID issueId, UUID tenantId, UUID userId, UUID actorId) {
        Issue issue = findIssue(issueId, tenantId);
        User user = userRepository.findByIdAndTenantId(userId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (issue.getWatchers().add(user)) {
            issueRepository.save(issue);
            activityLogService.log(tenantId, "ISSUE", issueId, actorId, "WATCHER_ADDED",
                "watcher", null, userId.toString());
        }
        return toSummaries(issue);
    }

    @PreAuthorize("hasAuthority('issue:read')")
    public void unwatch(UUID issueId, UUID tenantId, UUID userId, UUID actorId) {
        Issue issue = findIssue(issueId, tenantId);
        boolean removed = issue.getWatchers().removeIf(watcher -> watcher.getId().equals(userId));
        if (removed) {
            issueRepository.save(issue);
            activityLogService.log(tenantId, "ISSUE", issueId, actorId, "WATCHER_REMOVED",
                "watcher", userId.toString(), null);
        }
    }

    private Issue findIssue(UUID issueId, UUID tenantId) {
        return issueRepository.findByIdAndTenantId(issueId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));
    }

    private List<UserSummary> toSummaries(Issue issue) {
        return issue.getWatchers().stream()
            .sorted(Comparator.comparing(user -> displayName(user).toLowerCase()))
            .map(this::toSummary)
            .toList();
    }

    private UserSummary toSummary(User user) {
        return UserSummary.builder()
            .id(user.getId())
            .email(user.getEmail())
            .username(user.getUsername())
            .fullName(user.getFullName())
            .avatarUrl(user.getAvatarUrl())
            .build();
    }

    private String displayName(User user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) return user.getFullName();
        return user.getUsername();
    }
}
