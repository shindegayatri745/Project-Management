package com.projectmanagement.dto.collaboration;

import java.time.Instant;

public record ActivityLogResponse(
        Long id,
        Long projectId,
        Long actorId,
        String actorName,
        String action,
        String entityType,
        Long entityId,
        String details,
        Instant createdAt
) {
}
