package com.promanage.util;

import com.promanage.dto.response.CommentResponse;
import com.promanage.dto.response.UserSummary;
import com.promanage.entity.Comment;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CommentMapper {
    public CommentResponse toResponse(Comment comment, List<CommentResponse> replies) {
        return CommentResponse.builder()
            .id(comment.getId())
            .issueId(comment.getIssue().getId())
            .author(UserSummary.builder()
                .id(comment.getAuthor().getId())
                .email(comment.getAuthor().getEmail())
                .username(comment.getAuthor().getUsername())
                .fullName(comment.getAuthor().getFullName())
                .avatarUrl(comment.getAuthor().getAvatarUrl())
                .build())
            .body(comment.getBody())
            .bodyFormat(comment.getBodyFormat())
            .edited(comment.isEdited())
            .editedAt(comment.getEditedAt())
            .replies(replies)
            .createdAt(comment.getCreatedAt())
            .updatedAt(comment.getUpdatedAt())
            .build();
    }
}
