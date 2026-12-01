package com.projectmanagement.dto.collaboration;

import java.time.Instant;

public record CommentResponse(
        Long id,
        Long taskId,
        Long authorId,
        String authorName,
        String content,
        Instant createdAt,
        Instant updatedAt
) {
}
