package com.projectmanagement.dto.task;

import com.projectmanagement.entity.TaskStatus;

public record TaskDependencyResponse(
        Long id,
        Long taskId,
        Long dependsOnTaskId,
        String dependsOnTaskTitle,
        TaskStatus dependsOnTaskStatus
) {
}
