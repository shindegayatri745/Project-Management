package com.projectmanagement.service.impl;

import com.projectmanagement.dto.project.AddProjectMemberRequest;
import com.projectmanagement.dto.project.ProjectMemberResponse;
import com.projectmanagement.dto.project.ProjectRequest;
import com.projectmanagement.dto.project.ProjectResponse;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.BadRequestException;
import com.projectmanagement.exception.ConflictException;
import com.projectmanagement.exception.DuplicateResourceException;
import com.projectmanagement.exception.ResourceNotFoundException;
import com.projectmanagement.notification.NotificationService;
import com.projectmanagement.repository.ProjectMemberRepository;
import com.projectmanagement.repository.ProjectRepository;
import com.projectmanagement.repository.TaskRepository;
import com.projectmanagement.repository.UserRepository;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.ActivityLogService;
import com.projectmanagement.service.ProjectService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            TaskRepository taskRepository,
            ActivityLogService activityLogService,
            NotificationService notificationService) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProjectResponse> getProjects(
            CustomUserDetails currentUser,
            String search,
            ProjectStatus status,
            Priority priority,
            Pageable pageable) {
        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        return projectRepository.findAccessibleProjects(
                        currentUser.getId(), isAdmin, normalizedSearch, status, priority, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long projectId, CustomUserDetails currentUser) {
        Project project = findProjectOrThrow(projectId);
        verifyProjectReadAccess(project, currentUser);
        return toResponse(project);
    }

    @Override
    @Transactional
    public ProjectResponse createProject(ProjectRequest request, CustomUserDetails currentUser) {
        validateDates(request);

        User manager;
        if (currentUser.getRole() == RoleName.ADMIN && request.managerId() != null) {
            manager = userRepository.findById(request.managerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Manager not found with id: " + request.managerId()));
            if (manager.getRole().getName() == RoleName.EMPLOYEE) {
                throw new BadRequestException("Assigned manager must have ADMIN or PROJECT_MANAGER role");
            }
        } else {
            manager = userRepository.findById(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));
        }

        Project project = new Project();
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setEndDate(request.endDate());
        project.setPriority(request.priority() != null ? request.priority() : Priority.MEDIUM);
        project.setStatus(request.status() != null ? request.status() : ProjectStatus.PLANNING);
        project.setManager(manager);

        Project saved = projectRepository.save(project);
        User actor = userRepository.findById(currentUser.getId()).orElse(manager);
        activityLogService.record(saved, actor, "PROJECT_CREATED", "PROJECT", saved.getId(),
                actor.getFullName() + " created project '" + saved.getName() + "'");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, ProjectRequest request, CustomUserDetails currentUser) {
        Project project = findProjectOrThrow(projectId);
        verifyProjectManageAccess(project, currentUser);
        validateDates(request);

        if (currentUser.getRole() == RoleName.ADMIN && request.managerId() != null) {
            User manager = userRepository.findById(request.managerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Manager not found with id: " + request.managerId()));
            if (manager.getRole().getName() == RoleName.EMPLOYEE) {
                throw new BadRequestException("Assigned manager must have ADMIN or PROJECT_MANAGER role");
            }
            project.setManager(manager);
        }

        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setEndDate(request.endDate());
        if (request.priority() != null) {
            project.setPriority(request.priority());
        }
        if (request.status() != null) {
            project.setStatus(request.status());
        }

        Project saved = projectRepository.save(project);
        userRepository.findById(currentUser.getId()).ifPresent(actor ->
                activityLogService.record(saved, actor, "PROJECT_UPDATED", "PROJECT", saved.getId(),
                        actor.getFullName() + " updated project '" + saved.getName() + "'"));
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteProject(Long projectId, CustomUserDetails currentUser) {
        Project project = findProjectOrThrow(projectId);
        verifyProjectManageAccess(project, currentUser);

        long activeInProgress = taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.IN_PROGRESS);
        long activeInReview = taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.IN_REVIEW);
        if (activeInProgress > 0 || activeInReview > 0) {
            throw new ConflictException("Cannot delete project while tasks are IN_PROGRESS or IN_REVIEW");
        }
        projectRepository.delete(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> getMembers(Long projectId, CustomUserDetails currentUser) {
        Project project = findProjectOrThrow(projectId);
        verifyProjectReadAccess(project, currentUser);
        return projectMemberRepository.findByProjectIdWithUser(projectId).stream()
                .map(this::toMemberResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProjectMemberResponse addMember(Long projectId, AddProjectMemberRequest request, CustomUserDetails currentUser) {
        Project project = findProjectOrThrow(projectId);
        verifyProjectManageAccess(project, currentUser);

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, request.userId())) {
            throw new DuplicateResourceException("User is already a member of this project");
        }

        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + request.userId()));
        if (!user.isActive()) {
            throw new BadRequestException("Cannot add a deactivated user to a project");
        }

        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setUser(user);
        member.setProjectRole((request.projectRole() == null || request.projectRole().isBlank())
                ? "MEMBER"
                : request.projectRole().trim());

        ProjectMember savedMember = projectMemberRepository.save(member);
        userRepository.findById(currentUser.getId()).ifPresent(actor ->
                activityLogService.record(project, actor, "EMPLOYEE_ASSIGNED", "PROJECT", project.getId(),
                        user.getFullName() + " was added to project '" + project.getName() + "'"));
        notificationService.notifyUser(
                user,
                NotificationType.PROJECT_ADDED,
                "You were added to project: " + project.getName(),
                project.getId(),
                false,
                null
        );
        return toMemberResponse(savedMember);
    }

    @Override
    @Transactional
    public void removeMember(Long projectId, Long userId, CustomUserDetails currentUser) {
        Project project = findProjectOrThrow(projectId);
        verifyProjectManageAccess(project, currentUser);

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Project membership not found"));
        projectMemberRepository.delete(member);
    }

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
    }

    private void verifyProjectReadAccess(Project project, CustomUserDetails currentUser) {
        if (currentUser.getRole() == RoleName.ADMIN) {
            return;
        }
        boolean isManager = project.getManager().getId().equals(currentUser.getId());
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), currentUser.getId());
        if (!isManager && !isMember) {
            throw new AccessDeniedException("You are not authorized to access this project");
        }
    }

    private void verifyProjectManageAccess(Project project, CustomUserDetails currentUser) {
        if (currentUser.getRole() == RoleName.ADMIN) {
            return;
        }
        if (currentUser.getRole() == RoleName.PROJECT_MANAGER
                && project.getManager().getId().equals(currentUser.getId())) {
            return;
        }
        throw new AccessDeniedException("Only an ADMIN or the owning PROJECT_MANAGER can modify this project");
    }

    private void validateDates(ProjectRequest request) {
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw new BadRequestException("Project end date cannot be before start date");
        }
    }

    private ProjectResponse toResponse(Project project) {
        long total = taskRepository.countByProjectId(project.getId());
        long completed = taskRepository.countByProjectIdAndStatus(project.getId(), TaskStatus.COMPLETED);
        double progress = total == 0 ? 0.0 : Math.round(((double) completed / total) * 10000.0) / 100.0;

        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStartDate(),
                project.getEndDate(),
                project.getPriority(),
                project.getStatus(),
                project.getManager().getId(),
                project.getManager().getFullName(),
                total,
                completed,
                progress,
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }

    private ProjectMemberResponse toMemberResponse(ProjectMember member) {
        User u = member.getUser();
        return new ProjectMemberResponse(
                member.getId(),
                u.getId(),
                u.getFullName(),
                u.getEmail(),
                u.getRole().getName(),
                u.getDepartment(),
                u.getDesignation(),
                member.getProjectRole(),
                member.getJoinedAt()
        );
    }
}
