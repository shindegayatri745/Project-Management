package com.projectmanagement.dto.project;

import com.projectmanagement.entity.Priority;
import com.projectmanagement.entity.ProjectStatus;

import java.time.Instant;
import java.time.LocalDate;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        Priority priority,
        ProjectStatus status,
        Long managerId,
        String managerName,
        long totalTasks,
        long completedTasks,
        double progressPercentage,
        Instant createdAt,
        Instant updatedAt
) {
}
