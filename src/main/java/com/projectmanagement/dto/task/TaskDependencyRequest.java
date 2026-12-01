package com.projectmanagement.dto.task;

import jakarta.validation.constraints.NotNull;

public record TaskDependencyRequest(
        @NotNull(message = "Prerequisite task ID is required")
        Long dependsOnTaskId
) {
}
