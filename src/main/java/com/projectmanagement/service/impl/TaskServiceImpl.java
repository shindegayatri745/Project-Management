package com.projectmanagement.service.impl;

import com.projectmanagement.dto.task.*;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.BadRequestException;
import com.projectmanagement.exception.ConflictException;
import com.projectmanagement.exception.DuplicateResourceException;
import com.projectmanagement.exception.ResourceNotFoundException;
import com.projectmanagement.notification.NotificationService;
import com.projectmanagement.repository.*;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.ActivityLogService;
import com.projectmanagement.service.TaskService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final TaskDependencyRepository taskDependencyRepository;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public TaskServiceImpl(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            TaskDependencyRepository taskDependencyRepository,
            ActivityLogService activityLogService,
            NotificationService notificationService) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.taskDependencyRepository = taskDependencyRepository;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TaskResponse> searchTasks(
            CustomUserDetails currentUser,
            Long projectId,
            TaskStatus status,
            Priority priority,
            Long assigneeId,
            String search,
            boolean overdueOnly,
            Pageable pageable) {
        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        return taskRepository.searchAccessibleTasks(
                        currentUser.getId(),
                        isAdmin,
                        projectId,
                        status,
                        priority,
                        assigneeId,
                        normalizedSearch,
                        overdueOnly,
                        LocalDate.now(),
                        pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long taskId, CustomUserDetails currentUser) {
        Task task = findTaskOrThrow(taskId);
        verifyTaskReadAccess(task, currentUser);
        return toResponse(task);
    }

    @Override
    @Transactional
    public TaskResponse createTask(TaskRequest request, CustomUserDetails currentUser) {
        Project project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + request.projectId()));
        verifyProjectManageAccess(project, currentUser);
        validateTaskDates(request, project);

        User creator = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));

        User assignee = resolveAssignee(request.assigneeId(), project);

        Task task = new Task();
        task.setProject(project);
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setAssignee(assignee);
        task.setCreatedBy(creator);
        task.setPriority(request.priority() != null ? request.priority() : Priority.MEDIUM);
        task.setStatus(TaskStatus.TO_DO);
        task.setStartDate(request.startDate());
        task.setDueDate(request.dueDate());
        task.setEstimatedHours(request.estimatedHours());

        Task saved = taskRepository.save(task);
        activityLogService.record(project, creator, "TASK_CREATED", "TASK", saved.getId(),
                creator.getFullName() + " created task '" + saved.getTitle() + "'");
        if (assignee != null) {
            activityLogService.record(project, creator, "TASK_ASSIGNED", "TASK", saved.getId(),
                    "Task '" + saved.getTitle() + "' assigned to " + assignee.getFullName());
            notificationService.notifyUser(
                    assignee,
                    NotificationType.TASK_ASSIGNED,
                    "New task assigned to you: " + saved.getTitle(),
                    saved.getId(),
                    true,
                    "New Task Assigned: " + saved.getTitle()
            );
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public TaskResponse updateTask(Long taskId, TaskRequest request, CustomUserDetails currentUser) {
        Task task = findTaskOrThrow(taskId);
        Project project = task.getProject();
        verifyProjectManageAccess(project, currentUser);
        validateTaskDates(request, project);

        User assignee = resolveAssignee(request.assigneeId(), project);
        Priority oldPriority = task.getPriority();
        User oldAssignee = task.getAssignee();

        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setAssignee(assignee);
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        task.setStartDate(request.startDate());
        task.setDueDate(request.dueDate());
        task.setEstimatedHours(request.estimatedHours());

        Task saved = taskRepository.save(task);
        userRepository.findById(currentUser.getId()).ifPresent(actor -> {
            if (request.priority() != null && oldPriority != request.priority()) {
                activityLogService.record(project, actor, "PRIORITY_CHANGED", "TASK", saved.getId(),
                        "Priority changed from " + oldPriority + " to " + request.priority() + " on '" + saved.getTitle() + "'");
            }
            boolean assigneeChanged = assignee != null && (oldAssignee == null || !oldAssignee.getId().equals(assignee.getId()));
            if (assigneeChanged) {
                activityLogService.record(project, actor, "TASK_ASSIGNED", "TASK", saved.getId(),
                        "Task '" + saved.getTitle() + "' assigned to " + assignee.getFullName());
                notificationService.notifyUser(
                        assignee,
                        NotificationType.TASK_REASSIGNED,
                        "Task assigned to you: " + saved.getTitle(),
                        saved.getId(),
                        true,
                        "Task Assigned: " + saved.getTitle()
                );
            }
        });
        return toResponse(saved);
    }

    @Override
    @Transactional
    public TaskResponse updateTaskStatus(Long taskId, TaskStatusUpdateRequest request, CustomUserDetails currentUser) {
        Task task = findTaskOrThrow(taskId);
        TaskStatus targetStatus = request.status();

        boolean isAdminOrOwningPm = isAdminOrOwningPm(task.getProject(), currentUser);
        boolean isAssignedEmployee = task.getAssignee() != null
                && task.getAssignee().getId().equals(currentUser.getId());

        if (!isAdminOrOwningPm && !isAssignedEmployee) {
            throw new AccessDeniedException("You are not authorized to update this task's status");
        }

        // Employees can move their assigned tasks TO_DO <-> IN_PROGRESS -> IN_REVIEW,
        // but only ADMIN or the owning PROJECT_MANAGER can mark COMPLETED.
        if (!isAdminOrOwningPm && targetStatus == TaskStatus.COMPLETED) {
            throw new AccessDeniedException("Only a Project Manager or Admin can mark a task as COMPLETED");
        }

        // Enforce prerequisite dependencies before starting or completing a task
        if (targetStatus == TaskStatus.IN_PROGRESS || targetStatus == TaskStatus.COMPLETED) {
            List<TaskDependency> prerequisites = taskDependencyRepository.findPrerequisitesByTaskId(taskId);
            List<String> incomplete = prerequisites.stream()
                    .map(TaskDependency::getDependsOnTask)
                    .filter(prereq -> prereq.getStatus() != TaskStatus.COMPLETED)
                    .map(prereq -> "#" + prereq.getId() + " (" + prereq.getTitle() + ")")
                    .toList();
            if (!incomplete.isEmpty()) {
                throw new ConflictException(
                        "Cannot move task to " + targetStatus + " until prerequisite task(s) are COMPLETED: "
                                + String.join(", ", incomplete));
            }
        }

        TaskStatus oldStatus = task.getStatus();
        task.setStatus(targetStatus);
        Task saved = taskRepository.save(task);
        userRepository.findById(currentUser.getId()).ifPresent(actor ->
                activityLogService.record(task.getProject(), actor, "TASK_STATUS_CHANGED", "TASK", saved.getId(),
                        actor.getFullName() + " moved '" + saved.getTitle() + "' from " + oldStatus + " to " + targetStatus));
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteTask(Long taskId, CustomUserDetails currentUser) {
        Task task = findTaskOrThrow(taskId);
        verifyProjectManageAccess(task.getProject(), currentUser);
        taskRepository.delete(task);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskDependencyResponse> getDependencies(Long taskId, CustomUserDetails currentUser) {
        Task task = findTaskOrThrow(taskId);
        verifyTaskReadAccess(task, currentUser);
        return taskDependencyRepository.findPrerequisitesByTaskId(taskId).stream()
                .map(this::toDependencyResponse)
                .toList();
    }

    @Override
    @Transactional
    public TaskDependencyResponse addDependency(
            Long taskId,
            TaskDependencyRequest request,
            CustomUserDetails currentUser) {
        Task task = findTaskOrThrow(taskId);
        verifyProjectManageAccess(task.getProject(), currentUser);

        Long prereqId = request.dependsOnTaskId();
        if (taskId.equals(prereqId)) {
            throw new BadRequestException("A task cannot depend on itself");
        }

        Task prereqTask = findTaskOrThrow(prereqId);
        if (!task.getProject().getId().equals(prereqTask.getProject().getId())) {
            throw new BadRequestException("Task dependencies must belong to the same project");
        }

        if (taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(taskId, prereqId)) {
            throw new DuplicateResourceException("This dependency already exists");
        }

        // Prevent circular dependencies: check if prereqTask already depends (directly or transitively) on taskId
        if (createsCycle(taskId, prereqId)) {
            throw new ConflictException("Circular dependency detected: prerequisite task already depends on this task");
        }

        TaskDependency dependency = new TaskDependency();
        dependency.setTask(task);
        dependency.setDependsOnTask(prereqTask);

        return toDependencyResponse(taskDependencyRepository.save(dependency));
    }

    @Override
    @Transactional
    public void removeDependency(Long taskId, Long dependsOnTaskId, CustomUserDetails currentUser) {
        Task task = findTaskOrThrow(taskId);
        verifyProjectManageAccess(task.getProject(), currentUser);

        TaskDependency dependency = taskDependencyRepository.findByTaskIdAndDependsOnTaskId(taskId, dependsOnTaskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task dependency not found"));
        taskDependencyRepository.delete(dependency);
    }

    private boolean createsCycle(Long targetTaskId, Long prereqTaskId) {
        Set<Long> visited = new HashSet<>();
        Deque<Long> stack = new ArrayDeque<>();
        stack.push(prereqTaskId);

        while (!stack.isEmpty()) {
            Long currentId = stack.pop();
            if (currentId.equals(targetTaskId)) {
                return true;
            }
            if (visited.add(currentId)) {
                for (TaskDependency dep : taskDependencyRepository.findPrerequisitesByTaskId(currentId)) {
                    stack.push(dep.getDependsOnTask().getId());
                }
            }
        }
        return false;
    }

    private User resolveAssignee(Long assigneeId, Project project) {
        if (assigneeId == null) {
            return null;
        }
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignee not found with id: " + assigneeId));
        if (!assignee.isActive()) {
            throw new BadRequestException("Cannot assign task to a deactivated user");
        }
        boolean isManager = project.getManager().getId().equals(assigneeId);
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), assigneeId);
        if (!isManager && !isMember) {
            throw new BadRequestException("Assignee must be a member or manager of the project");
        }
        return assignee;
    }

    private void validateTaskDates(TaskRequest request, Project project) {
        if (request.startDate() != null && request.dueDate() != null
                && request.dueDate().isBefore(request.startDate())) {
            throw new BadRequestException("Task due date cannot be before start date");
        }
        if (request.dueDate() != null && project.getEndDate() != null
                && request.dueDate().isAfter(project.getEndDate())) {
            throw new BadRequestException("Task due date cannot exceed project end date (" + project.getEndDate() + ")");
        }
    }

    private Task findTaskOrThrow(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
    }

    private boolean isAdminOrOwningPm(Project project, CustomUserDetails currentUser) {
        return currentUser.getRole() == RoleName.ADMIN
                || (currentUser.getRole() == RoleName.PROJECT_MANAGER
                && project.getManager().getId().equals(currentUser.getId()));
    }

    private void verifyProjectManageAccess(Project project, CustomUserDetails currentUser) {
        if (!isAdminOrOwningPm(project, currentUser)) {
            throw new AccessDeniedException("Only an ADMIN or the owning PROJECT_MANAGER can manage tasks in this project");
        }
    }

    private void verifyTaskReadAccess(Task task, CustomUserDetails currentUser) {
        if (isAdminOrOwningPm(task.getProject(), currentUser)) {
            return;
        }
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(task.getProject().getId(), currentUser.getId());
        boolean isAssignee = task.getAssignee() != null && task.getAssignee().getId().equals(currentUser.getId());
        if (!isMember && !isAssignee) {
            throw new AccessDeniedException("You are not authorized to view this task");
        }
    }

    private TaskResponse toResponse(Task task) {
        List<TaskDependencyResponse> prereqs = taskDependencyRepository.findPrerequisitesByTaskId(task.getId())
                .stream()
                .map(this::toDependencyResponse)
                .toList();

        boolean overdue = task.getDueDate() != null
                && task.getDueDate().isBefore(LocalDate.now())
                && task.getStatus() != TaskStatus.COMPLETED;

        return new TaskResponse(
                task.getId(),
                task.getProject().getId(),
                task.getProject().getName(),
                task.getTitle(),
                task.getDescription(),
                task.getAssignee() != null ? task.getAssignee().getId() : null,
                task.getAssignee() != null ? task.getAssignee().getFullName() : null,
                task.getCreatedBy().getId(),
                task.getCreatedBy().getFullName(),
                task.getPriority(),
                task.getStatus(),
                task.getStartDate(),
                task.getDueDate(),
                task.getEstimatedHours(),
                overdue,
                prereqs,
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }

    private TaskDependencyResponse toDependencyResponse(TaskDependency td) {
        Task prereq = td.getDependsOnTask();
        return new TaskDependencyResponse(
                td.getId(),
                td.getTask().getId(),
                prereq.getId(),
                prereq.getTitle(),
                prereq.getStatus()
        );
    }
}
