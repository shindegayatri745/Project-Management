package com.projectmanagement.dto.user;

import com.projectmanagement.entity.RoleName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100)
        String fullName,

        @NotNull(message = "Role is required")
        RoleName role,

        @Size(max = 100)
        String department,

        @Size(max = 100)
        String designation
) {
}
