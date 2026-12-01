package com.projectmanagement.dto.notification;

import com.projectmanagement.entity.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String message,
        Long referenceId,
        boolean read,
        Instant createdAt
) {
}
