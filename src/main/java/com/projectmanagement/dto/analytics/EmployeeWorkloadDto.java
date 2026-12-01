package com.projectmanagement.dto.analytics;

public record EmployeeWorkloadDto(
        Long employeeId,
        String employeeName,
        String department,
        long activeTasksCount,
        long overdueTasksCount
) {
}
