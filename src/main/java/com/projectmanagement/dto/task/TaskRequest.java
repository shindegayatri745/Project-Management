package com.projectmanagement.dto.task;

import com.projectmanagement.entity.Priority;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TaskRequest(
        @NotNull(message = "Project ID is required")
        Long projectId,

        @NotBlank(message = "Task title is required")
        @Size(min = 2, max = 200)
        String title,

        String description,

        Long assigneeId,

        Priority priority,

        LocalDate startDate,

        LocalDate dueDate,

        @DecimalMin(value = "0.25", message = "Estimated hours must be positive")
        BigDecimal estimatedHours
) {
}
