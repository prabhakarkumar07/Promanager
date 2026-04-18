package com.promanage.service.impl;

import com.promanage.dto.request.CreateCommentRequest;
import com.promanage.dto.request.UpdateCommentRequest;
import com.promanage.dto.response.CommentResponse;
import com.promanage.dto.response.PagedResponse;
import com.promanage.entity.Comment;
import com.promanage.entity.Issue;
import com.promanage.exception.BusinessException;
import com.promanage.exception.ResourceNotFoundException;
import com.promanage.repository.CommentRepository;
import com.promanage.repository.IssueRepository;
import com.promanage.repository.UserRepository;
import com.promanage.service.CommentService;
import com.promanage.util.CommentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final ActivityLogServiceImpl activityLogService;
    private final NotificationServiceImpl notificationService;
    private final CommentMapper commentMapper;
    private static final Pattern MENTION_PATTERN = Pattern.compile("@([A-Za-z0-9._-]{2,50})");

    @Transactional(readOnly = true)
    public PagedResponse<CommentResponse> listByIssue(UUID issueId, UUID tenantId, int page, int size) {
        Issue issue = issueRepository.findByIdAndTenantId(issueId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));

        Page<Comment> result = commentRepository.findByIssueIdAndParentIsNull(
            issue.getId(),
            PageRequest.of(page, Math.min(size, 50), Sort.by(Sort.Direction.ASC, "createdAt")));

        Page<CommentResponse> mapped = result.map(this::toResponseWithReplies);
        return PagedResponse.<CommentResponse>builder()
            .content(mapped.getContent())
            .page(mapped.getNumber())
            .size(mapped.getSize())
            .totalElements(mapped.getTotalElements())
            .totalPages(mapped.getTotalPages())
            .last(mapped.isLast())
            .build();
    }

    @PreAuthorize("hasAuthority('comment:create')")
    public CommentResponse create(UUID issueId, UUID tenantId, UUID actorId, CreateCommentRequest req) {
        Issue issue = issueRepository.findByIdAndTenantId(issueId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));

        Comment parent = null;
        if (req.getParentId() != null) {
            parent = commentRepository.findByIdAndTenantId(req.getParentId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found"));
            if (!parent.getIssue().getId().equals(issueId)) {
                throw new BusinessException("Reply parent must belong to the same issue");
            }
        }

        Comment comment = Comment.builder()
            .tenant(issue.getTenant())
            .issue(issue)
            .author(userRepository.getReferenceById(actorId))
            .parent(parent)
            .body(req.getBody())
            .bodyFormat(req.getBodyFormat() != null ? req.getBodyFormat() : "MARKDOWN")
            .build();

        comment = commentRepository.save(comment);
        activityLogService.log(tenantId, "ISSUE", issueId, actorId, "COMMENTED", null, null, null);
        notifyMentions(issue, tenantId, actorId, req.getBody());
        return commentMapper.toResponse(comment, List.of());
    }

    @PreAuthorize("hasAuthority('comment:update_own')")
    public CommentResponse update(UUID commentId, UUID tenantId, UUID actorId, UpdateCommentRequest req) {
        Comment comment = commentRepository.findByIdAndTenantId(commentId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        requireAuthor(comment, actorId);

        String oldBody = comment.getBody();
        comment.setBody(req.getBody());
        comment.setEdited(true);
        comment.setEditedAt(Instant.now());

        Comment saved = commentRepository.save(comment);
        activityLogService.log(tenantId, "ISSUE", saved.getIssue().getId(), actorId, "COMMENT_EDITED",
            "comment", oldBody, req.getBody());
        return toResponseWithReplies(saved);
    }

    @PreAuthorize("hasAuthority('comment:delete_own')")
    public void delete(UUID commentId, UUID tenantId, UUID actorId) {
        Comment comment = commentRepository.findByIdAndTenantId(commentId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        requireAuthor(comment, actorId);

        UUID issueId = comment.getIssue().getId();
        commentRepository.delete(comment);
        activityLogService.log(tenantId, "ISSUE", issueId, actorId, "COMMENT_DELETED", null, null, null);
    }

    private CommentResponse toResponseWithReplies(Comment comment) {
        List<CommentResponse> replies = commentRepository.findByParentId(comment.getId()).stream()
            .map(reply -> commentMapper.toResponse(reply, List.of()))
            .toList();
        return commentMapper.toResponse(comment, replies);
    }

    private void requireAuthor(Comment comment, UUID actorId) {
        if (!comment.getAuthor().getId().equals(actorId)) {
            throw new BusinessException("Only the comment author can change this comment");
        }
    }

    private void notifyMentions(Issue issue, UUID tenantId, UUID actorId, String body) {
        for (String username : extractMentions(body)) {
            userRepository.findByTenantIdAndUsername(tenantId, username)
                .ifPresent(user -> {
                    notificationService.notifyMention(issue.getId(), tenantId, actorId, user.getId());
                    issue.getWatchers().add(user);
                });
        }
        issueRepository.save(issue);
    }

    private Set<String> extractMentions(String body) {
        Set<String> usernames = new LinkedHashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(body == null ? "" : body);
        while (matcher.find()) {
            usernames.add(matcher.group(1));
        }
        return usernames;
    }
}
