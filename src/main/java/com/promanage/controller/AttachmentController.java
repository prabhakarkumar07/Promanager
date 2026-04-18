package com.promanage.controller;

import com.promanage.dto.response.AttachmentResponse;
import com.promanage.filter.AppUserPrincipal;
import com.promanage.service.AttachmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Attachments")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PostMapping(value = "/issues/{issueId}/attachments",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload attachment to issue")
    public ResponseEntity<AttachmentResponse> upload(
            @PathVariable UUID issueId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(attachmentService.upload(issueId, file,
                UUID.fromString(principal.getUserId())));
    }

    @GetMapping("/issues/{issueId}/attachments")
    @Operation(summary = "List attachments for an issue")
    public ResponseEntity<List<AttachmentResponse>> list(@PathVariable UUID issueId) {
        return ResponseEntity.ok(attachmentService.listByIssue(issueId));
    }

    @GetMapping("/attachments/{id}/download-url")
    @Operation(summary = "Get pre-signed download URL")
    public ResponseEntity<String> downloadUrl(@PathVariable UUID id) {
        return ResponseEntity.ok(attachmentService.generatePresignedUrl(id));
    }

    @DeleteMapping("/attachments/{id}")
    @Operation(summary = "Delete attachment")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        attachmentService.delete(id, UUID.fromString(principal.getUserId()));
        return ResponseEntity.noContent().build();
    }
}
