package com.projectmanagement.dto.task;

import com.projectmanagement.entity.Priority;
import com.projectmanagement.entity.TaskStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TaskResponse(
        Long id,
        Long projectId,
        String projectName,
        String title,
        String description,
        Long assigneeId,
        String assigneeName,
        Long createdById,
        String createdByName,
        Priority priority,
        TaskStatus status,
        LocalDate startDate,
        LocalDate dueDate,
        BigDecimal estimatedHours,
        boolean overdue,
        List<TaskDependencyResponse> prerequisites,
        Instant createdAt,
        Instant updatedAt
) {
}
