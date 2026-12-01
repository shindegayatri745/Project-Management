package com.projectmanagement.dto.auth;

import com.projectmanagement.entity.RoleName;

public record UserSummaryDto(
        Long id,
        String fullName,
        String email,
        RoleName role,
        String department,
        String designation,
        boolean active
) {
}
