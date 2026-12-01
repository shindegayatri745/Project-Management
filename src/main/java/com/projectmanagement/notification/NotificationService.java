package com.projectmanagement.notification;

import com.projectmanagement.dto.notification.NotificationResponse;
import com.projectmanagement.entity.NotificationType;
import com.projectmanagement.entity.User;
import com.projectmanagement.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    void notifyUser(User recipient, NotificationType type, String message, Long referenceId, boolean sendEmail, String emailSubject);
    Page<NotificationResponse> getMyNotifications(CustomUserDetails currentUser, Pageable pageable);
    long getUnreadCount(CustomUserDetails currentUser);
    NotificationResponse markAsRead(Long notificationId, CustomUserDetails currentUser);
    int markAllAsRead(CustomUserDetails currentUser);
}
