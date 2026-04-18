package com.promanage.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class CommentResponse {
    UUID id;
    UUID issueId;
    UserSummary author;
    String body;
    String bodyFormat;
    boolean edited;
    Instant editedAt;
    List<CommentResponse> replies;
    Instant createdAt;
    Instant updatedAt;
}

// ─── Attachment Responses ────────────────────────────────────────────────────
