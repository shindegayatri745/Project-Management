package com.projectmanagement.dto.analytics;

import java.math.BigDecimal;
import java.util.Map;

public record EmployeeAnalyticsResponse(
        long assignedProjects,
        long totalAssignedTasks,
        long toDoTasks,
        long inProgressTasks,
        long inReviewTasks,
        long completedTasks,
        long overdueTasks,
        Map<String, Long> taskDistribution,
        BigDecimal totalLoggedHours,
        long unreadNotifications
) {
}
