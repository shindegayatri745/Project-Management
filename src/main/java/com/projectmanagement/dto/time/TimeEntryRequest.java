package com.projectmanagement.dto.time;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record TimeEntryRequest(
        @NotNull(message = "Task ID is required")
        Long taskId,

        @NotNull(message = "Work date is required")
        LocalDate workDate,

        @NotNull(message = "Start time is required")
        LocalTime startTime,

        @NotNull(message = "End time is required")
        LocalTime endTime,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description
) {
}
