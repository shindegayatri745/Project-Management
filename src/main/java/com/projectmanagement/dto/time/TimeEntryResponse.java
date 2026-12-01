package com.projectmanagement.dto.time;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record TimeEntryResponse(
        Long id,
        Long employeeId,
        String employeeName,
        Long projectId,
        String projectName,
        Long taskId,
        String taskTitle,
        LocalDate workDate,
        LocalTime startTime,
        LocalTime endTime,
        BigDecimal totalHours,
        String description,
        Instant createdAt
) {
}
