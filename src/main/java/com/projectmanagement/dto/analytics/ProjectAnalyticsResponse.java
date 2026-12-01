package com.projectmanagement.dto.analytics;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ProjectAnalyticsResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        long completedTasks,
        long pendingTasks,
        long overdueTasks,
        double progressPercentage,
        Map<String, Long> taskDistribution,
        BigDecimal totalLoggedHours,
        List<EmployeeWorkloadDto> employeeWorkload
) {
}
