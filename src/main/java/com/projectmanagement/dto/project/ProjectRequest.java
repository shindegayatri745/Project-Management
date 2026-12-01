package com.projectmanagement.dto.project;

import com.projectmanagement.entity.Priority;
import com.projectmanagement.entity.ProjectStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProjectRequest(
        @NotBlank(message = "Project name is required")
        @Size(min = 2, max = 150)
        String name,

        String description,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        LocalDate endDate,

        Priority priority,

        ProjectStatus status,

        Long managerId
) {
}
