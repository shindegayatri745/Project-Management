package com.projectmanagement.dto.analytics;

import java.math.BigDecimal;
import java.util.Map;

public record AdminAnalyticsResponse(
        long totalEmployees,
        long activeEmployees,
        long totalProjects,
        long activeProjects,
        long completedProjects,
        long totalTasks,
        long overdueTasks,
        Map<String, Long> taskDistribution,
        BigDecimal totalLoggedHours
) {
}
