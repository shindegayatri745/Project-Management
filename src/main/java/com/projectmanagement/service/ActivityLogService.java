package com.projectmanagement.service;

import com.projectmanagement.dto.collaboration.ActivityLogResponse;
import com.projectmanagement.entity.Project;
import com.projectmanagement.entity.User;
import com.projectmanagement.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ActivityLogService {
    void record(Project project, User actor, String action, String entityType, Long entityId, String details);
    Page<ActivityLogResponse> getProjectActivity(Long projectId, CustomUserDetails currentUser, Pageable pageable);
    Page<ActivityLogResponse> getSystemActivity(Pageable pageable);
}
