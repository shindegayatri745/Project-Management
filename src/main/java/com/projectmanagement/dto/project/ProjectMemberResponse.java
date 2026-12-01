package com.projectmanagement.dto.project;

import com.projectmanagement.entity.RoleName;

import java.time.Instant;

public record ProjectMemberResponse(
        Long id,
        Long userId,
        String fullName,
        String email,
        RoleName systemRole,
        String department,
        String designation,
        String projectRole,
        Instant joinedAt
) {
}
