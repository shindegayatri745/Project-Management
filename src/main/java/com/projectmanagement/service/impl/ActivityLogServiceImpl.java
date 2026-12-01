package com.projectmanagement.service.impl;

import com.projectmanagement.dto.collaboration.ActivityLogResponse;
import com.projectmanagement.entity.ActivityLog;
import com.projectmanagement.entity.Project;
import com.projectmanagement.entity.RoleName;
import com.projectmanagement.entity.User;
import com.projectmanagement.exception.ResourceNotFoundException;
import com.projectmanagement.repository.ActivityLogRepository;
import com.projectmanagement.repository.ProjectMemberRepository;
import com.projectmanagement.repository.ProjectRepository;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.ActivityLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityLogServiceImpl implements ActivityLogService {

    private final ActivityLogRepository activityLogRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public ActivityLogServiceImpl(
            ActivityLogRepository activityLogRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository) {
        this.activityLogRepository = activityLogRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    @Override
    @Transactional
    public void record(Project project, User actor, String action, String entityType, Long entityId, String details) {
        ActivityLog log = new ActivityLog();
        log.setProject(project);
        log.setActor(actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        activityLogRepository.save(log);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ActivityLogResponse> getProjectActivity(Long projectId, CustomUserDetails currentUser, Pageable pageable) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        boolean isManager = project.getManager().getId().equals(currentUser.getId());
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(projectId, currentUser.getId());
        if (!isAdmin && !isManager && !isMember) {
            throw new AccessDeniedException("You are not authorized to view activity for this project");
        }

        return activityLogRepository.findByProjectIdWithActor(projectId, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ActivityLogResponse> getSystemActivity(Pageable pageable) {
        return activityLogRepository.findAllWithActor(pageable).map(this::toResponse);
    }

    private ActivityLogResponse toResponse(ActivityLog log) {
        return new ActivityLogResponse(
                log.getId(),
                log.getProject() != null ? log.getProject().getId() : null,
                log.getActor().getId(),
                log.getActor().getFullName(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getDetails(),
                log.getCreatedAt()
        );
    }
}
