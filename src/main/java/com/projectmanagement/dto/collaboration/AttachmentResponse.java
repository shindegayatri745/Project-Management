package com.projectmanagement.dto.collaboration;

import java.time.Instant;

public record AttachmentResponse(
        Long id,
        Long taskId,
        Long uploadedById,
        String uploadedByName,
        String originalFileName,
        String contentType,
        Long fileSize,
        Instant uploadedAt
) {
}
