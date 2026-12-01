package com.projectmanagement.dto.collaboration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotBlank(message = "Comment content cannot be empty")
        @Size(max = 5000, message = "Comment cannot exceed 5000 characters")
        String content
) {
}
