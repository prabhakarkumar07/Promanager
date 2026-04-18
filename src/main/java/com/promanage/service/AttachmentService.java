package com.promanage.service;

import com.promanage.dto.response.AttachmentResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public interface AttachmentService {
    AttachmentResponse upload(UUID issueId, MultipartFile file, UUID uploaderId);
    String generatePresignedUrl(UUID attachmentId);
    void delete(UUID attachmentId, UUID actorId);
    List<AttachmentResponse> listByIssue(UUID issueId);
}
