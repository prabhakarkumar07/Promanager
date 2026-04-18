package com.promanage.controller;

import com.promanage.dto.request.CreateCommentRequest;
import com.promanage.dto.request.UpdateCommentRequest;
import com.promanage.dto.response.CommentResponse;
import com.promanage.dto.response.PagedResponse;
import com.promanage.filter.AppUserPrincipal;
import com.promanage.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Comments", description = "Threaded issue comments")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/issues/{issueId}/comments")
    @Operation(summary = "List issue comments")
    public ResponseEntity<PagedResponse<CommentResponse>> list(
            @PathVariable UUID issueId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(commentService.listByIssue(
            issueId, UUID.fromString(principal.getTenantId()), page, size));
    }

    @PostMapping("/issues/{issueId}/comments")
    @Operation(summary = "Create issue comment or reply")
    public ResponseEntity<CommentResponse> create(
            @PathVariable UUID issueId,
            @Valid @RequestBody CreateCommentRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.create(
            issueId, UUID.fromString(principal.getTenantId()), UUID.fromString(principal.getUserId()), req));
    }

    @PutMapping("/comments/{commentId}")
    @Operation(summary = "Update own comment")
    public ResponseEntity<CommentResponse> update(
            @PathVariable UUID commentId,
            @Valid @RequestBody UpdateCommentRequest req,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(commentService.update(
            commentId, UUID.fromString(principal.getTenantId()), UUID.fromString(principal.getUserId()), req));
    }

    @DeleteMapping("/comments/{commentId}")
    @Operation(summary = "Delete own comment")
    public ResponseEntity<Void> delete(
            @PathVariable UUID commentId,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        commentService.delete(commentId, UUID.fromString(principal.getTenantId()), UUID.fromString(principal.getUserId()));
        return ResponseEntity.noContent().build();
    }
}
