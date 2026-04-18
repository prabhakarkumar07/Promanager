package com.promanage.service.impl;

import com.promanage.config.tenant.TenantContext;
import com.promanage.dto.response.AttachmentResponse;
import com.promanage.dto.response.UserSummary;
import com.promanage.entity.Attachment;
import com.promanage.entity.Issue;
import com.promanage.exception.BusinessException;
import com.promanage.exception.ResourceNotFoundException;
import com.promanage.repository.AttachmentRepository;
import com.promanage.repository.IssueRepository;
import com.promanage.repository.UserRepository;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AttachmentServiceImpl implements com.promanage.service.AttachmentService {

    private final MinioClient minioClient;
    private final AttachmentRepository attachmentRepository;
    private final IssueRepository issueRepository;
    private final UserRepository userRepository;

    @Value("${app.minio.bucket}")
    private String bucket;

    private static final long MAX_FILE_SIZE  = 10 * 1024 * 1024; // 10 MB
    private static final List<String> BLOCKED_TYPES = List.of(
        "application/x-executable", "application/x-sh",
        "application/x-msdownload", "application/x-bat"
    );

    public AttachmentResponse upload(UUID issueId, MultipartFile file, UUID uploaderId) {
        // Validate
        if (file.isEmpty())                         throw new BusinessException("File is empty");
        if (file.getSize() > MAX_FILE_SIZE)         throw new BusinessException("File exceeds 10 MB limit");
        if (BLOCKED_TYPES.contains(file.getContentType()))
            throw new BusinessException("File type not permitted");

        UUID tenantId = UUID.fromString(TenantContext.getTenantId());

        Issue issue = issueRepository.findByIdAndTenantId(issueId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));

        String objectKey = buildKey(tenantId, issueId, file.getOriginalFilename());

        try {
            // Ensure bucket exists
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }

            // Upload
            minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucket)
                .object(objectKey)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build());

            Attachment attachment = Attachment.builder()
                .tenant(issue.getTenant())
                .issue(issue)
                .uploader(userRepository.getReferenceById(uploaderId))
                .filename(objectKey)
                .originalName(file.getOriginalFilename())
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .storageKey(objectKey)
                .build();

            attachment = attachmentRepository.save(attachment);
            log.info("Attachment uploaded: {} for issue {}", objectKey, issueId);
            return toResponse(attachment);

        } catch (Exception ex) {
            log.error("MinIO upload failed for {}: {}", objectKey, ex.getMessage());
            throw new BusinessException("File upload failed: " + ex.getMessage());
        }
    }

    public String generatePresignedUrl(UUID attachmentId) {
        UUID tenantId = UUID.fromString(TenantContext.getTenantId());
        Attachment attachment = attachmentRepository.findByIdAndTenantId(attachmentId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));

        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .bucket(bucket)
                .object(attachment.getStorageKey())
                .method(Method.GET)
                .expiry(1, TimeUnit.HOURS)
                .build());
        } catch (Exception ex) {
            throw new BusinessException("Could not generate download URL");
        }
    }

    public void delete(UUID attachmentId, UUID actorId) {
        UUID tenantId = UUID.fromString(TenantContext.getTenantId());
        Attachment attachment = attachmentRepository.findByIdAndTenantId(attachmentId, tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));

        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                .bucket(bucket)
                .object(attachment.getStorageKey())
                .build());
            attachmentRepository.delete(attachment);
            log.info("Attachment deleted: {} by {}", attachmentId, actorId);
        } catch (Exception ex) {
            log.error("MinIO delete failed: {}", ex.getMessage());
            throw new BusinessException("File deletion failed");
        }
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> listByIssue(UUID issueId) {
        return attachmentRepository.findByIssueId(issueId).stream()
            .map(this::toResponse)
            .toList();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private String buildKey(UUID tenantId, UUID issueId, String filename) {
        String ext = filename != null && filename.contains(".")
            ? filename.substring(filename.lastIndexOf("."))
            : "";
        return String.format("tenants/%s/issues/%s/%s%s",
            tenantId, issueId, UUID.randomUUID(), ext);
    }

    private AttachmentResponse toResponse(Attachment a) {
        String downloadUrl = null;
        try {
            downloadUrl = generatePresignedUrl(a.getId());
        } catch (Exception ignored) {}

        return AttachmentResponse.builder()
            .id(a.getId())
            .filename(a.getFilename())
            .originalName(a.getOriginalName())
            .contentType(a.getContentType())
            .fileSize(a.getFileSize())
            .downloadUrl(downloadUrl)
            .uploader(UserSummary.builder()
                .id(a.getUploader().getId())
                .username(a.getUploader().getUsername())
                .fullName(a.getUploader().getFullName())
                .build())
            .createdAt(a.getCreatedAt())
            .build();
    }
}
