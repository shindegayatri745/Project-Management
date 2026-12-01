package com.projectmanagement.service.impl;

import com.projectmanagement.dto.analytics.AdminAnalyticsResponse;
import com.projectmanagement.dto.analytics.EmployeeAnalyticsResponse;
import com.projectmanagement.dto.analytics.EmployeeWorkloadDto;
import com.projectmanagement.dto.analytics.ProjectAnalyticsResponse;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.ResourceNotFoundException;
import com.projectmanagement.repository.*;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.AnalyticsService;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TimeEntryRepository timeEntryRepository;
    private final NotificationRepository notificationRepository;

    public AnalyticsServiceImpl(
            UserRepository userRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            TimeEntryRepository timeEntryRepository,
            NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.timeEntryRepository = timeEntryRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminAnalyticsResponse getAdminAnalytics() {
        List<User> allUsers = userRepository.findAll();
        long totalEmployees = allUsers.size();
        long activeEmployees = allUsers.stream().filter(User::isActive).count();

        List<Project> allProjects = projectRepository.findAll();
        long totalProjects = allProjects.size();
        long activeProjects = allProjects.stream().filter(p -> p.getStatus() == ProjectStatus.ACTIVE).count();
        long completedProjects = allProjects.stream().filter(p -> p.getStatus() == ProjectStatus.COMPLETED).count();

        List<Task> allTasks = taskRepository.findAll();
        LocalDate today = LocalDate.now();
        long overdueTasks = allTasks.stream().filter(t -> isOverdue(t, today)).count();
        Map<String, Long> distribution = buildDistribution(allTasks);

        BigDecimal totalHours = timeEntryRepository.sumHours(null, null, null, null, null);

        return new AdminAnalyticsResponse(
                totalEmployees,
                activeEmployees,
                totalProjects,
                activeProjects,
                completedProjects,
                allTasks.size(),
                overdueTasks,
                distribution,
                totalHours
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectAnalyticsResponse getProjectAnalytics(Long projectId, CustomUserDetails currentUser) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        boolean isOwningPm = currentUser.getRole() == RoleName.PROJECT_MANAGER
                && project.getManager().getId().equals(currentUser.getId());
        if (!isAdmin && !isOwningPm) {
            throw new AccessDeniedException("Only an ADMIN or the owning PROJECT_MANAGER can view project analytics");
        }

        List<Task> projectTasks = taskRepository.searchAccessibleTasks(
                currentUser.getId(), true, projectId, null, null, null, null, false, LocalDate.now(), Pageable.unpaged()
        ).getContent();

        LocalDate today = LocalDate.now();
        long totalTasks = projectTasks.size();
        long completedTasks = projectTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        long pendingTasks = totalTasks - completedTasks;
        long overdueTasks = projectTasks.stream().filter(t -> isOverdue(t, today)).count();
        double progress = totalTasks == 0 ? 0.0 : Math.round(((double) completedTasks / totalTasks) * 10000.0) / 100.0;

        Map<String, Long> distribution = buildDistribution(projectTasks);
        BigDecimal totalHours = timeEntryRepository.sumHours(null, projectId, null, null, null);

        Map<Long, List<Task>> tasksByAssignee = new LinkedHashMap<>();
        for (Task t : projectTasks) {
            if (t.getAssignee() != null && t.getStatus() != TaskStatus.COMPLETED) {
                tasksByAssignee.computeIfAbsent(t.getAssignee().getId(), k -> new ArrayList<>()).add(t);
            }
        }

        List<EmployeeWorkloadDto> workload = tasksByAssignee.values().stream()
                .map(list -> {
                    User emp = list.get(0).getAssignee();
                    long overdue = list.stream().filter(t -> isOverdue(t, today)).count();
                    return new EmployeeWorkloadDto(
                            emp.getId(),
                            emp.getFullName(),
                            emp.getDepartment(),
                            list.size(),
                            overdue
                    );
                })
                .toList();

        return new ProjectAnalyticsResponse(
                project.getId(),
                project.getName(),
                totalTasks,
                completedTasks,
                pendingTasks,
                overdueTasks,
                progress,
                distribution,
                totalHours,
                workload
        );
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeAnalyticsResponse getEmployeeAnalytics(CustomUserDetails currentUser) {
        long assignedProjects = projectRepository.findAccessibleProjects(
                currentUser.getId(), false, null, null, null, Pageable.unpaged()
        ).getTotalElements();

        List<Task> myTasks = taskRepository.searchAccessibleTasks(
                currentUser.getId(), false, null, null, null, currentUser.getId(), null, false, LocalDate.now(), Pageable.unpaged()
        ).getContent();

        LocalDate today = LocalDate.now();
        Map<String, Long> distribution = buildDistribution(myTasks);
        long overdue = myTasks.stream().filter(t -> isOverdue(t, today)).count();

        BigDecimal myHours = timeEntryRepository.sumHours(currentUser.getId(), null, null, null, null);
        long unreadNotifications = notificationRepository.countByRecipientIdAndReadFalse(currentUser.getId());

        return new EmployeeAnalyticsResponse(
                assignedProjects,
                myTasks.size(),
                distribution.getOrDefault(TaskStatus.TO_DO.name(), 0L),
                distribution.getOrDefault(TaskStatus.IN_PROGRESS.name(), 0L),
                distribution.getOrDefault(TaskStatus.IN_REVIEW.name(), 0L),
                distribution.getOrDefault(TaskStatus.COMPLETED.name(), 0L),
                overdue,
                distribution,
                myHours,
                unreadNotifications
        );
    }

    private boolean isOverdue(Task task, LocalDate today) {
        return task.getDueDate() != null
                && task.getDueDate().isBefore(today)
                && task.getStatus() != TaskStatus.COMPLETED;
    }

    private Map<String, Long> buildDistribution(List<Task> tasks) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            map.put(status.name(), 0L);
        }
        for (Task t : tasks) {
            map.merge(t.getStatus().name(), 1L, Long::sum);
        }
        return map;
    }
}
