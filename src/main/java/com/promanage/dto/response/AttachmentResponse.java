package com.promanage.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class AttachmentResponse {
    UUID id;
    String filename;
    String originalName;
    String contentType;
    Long fileSize;
    String downloadUrl;
    String thumbnailUrl;
    UserSummary uploader;
    Instant createdAt;
}

