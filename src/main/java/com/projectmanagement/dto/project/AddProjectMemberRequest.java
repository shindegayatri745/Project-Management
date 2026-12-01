package com.projectmanagement.dto.project;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddProjectMemberRequest(
        @NotNull(message = "User ID is required")
        Long userId,

        @Size(max = 50)
        String projectRole
) {
}
