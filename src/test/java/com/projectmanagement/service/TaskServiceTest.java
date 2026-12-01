package com.projectmanagement.service;

import com.projectmanagement.dto.task.TaskDependencyRequest;
import com.projectmanagement.dto.task.TaskStatusUpdateRequest;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.BadRequestException;
import com.projectmanagement.exception.ConflictException;
import com.projectmanagement.notification.NotificationService;
import com.projectmanagement.repository.*;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.ActivityLogService;
import com.projectmanagement.service.impl.TaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock private TaskRepository taskRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private UserRepository userRepository;
    @Mock private TaskDependencyRepository taskDependencyRepository;
    @Mock private ActivityLogService activityLogService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private TaskServiceImpl taskService;

    private User pmUser;
    private User empUser;
    private Project project;
    private Task taskA;
    private Task taskB;

    @BeforeEach
    void setUp() {
        Role pmRole = new Role(RoleName.PROJECT_MANAGER, "PM");
        Role empRole = new Role(RoleName.EMPLOYEE, "Employee");

        pmUser = new User();
        pmUser.setId(1L);
        pmUser.setFullName("Jordan PM");
        pmUser.setEmail("pm@test.local");
        pmUser.setPasswordHash("hash");
        pmUser.setRole(pmRole);
        pmUser.setActive(true);

        empUser = new User();
        empUser.setId(2L);
        empUser.setFullName("Alex Emp");
        empUser.setEmail("emp@test.local");
        empUser.setPasswordHash("hash");
        empUser.setRole(empRole);
        empUser.setActive(true);

        project = new Project();
        project.setId(100L);
        project.setName("Core Platform");
        project.setManager(pmUser);

        taskA = new Task();
        taskA.setId(10L);
        taskA.setProject(project);
        taskA.setTitle("Design Schema");
        taskA.setCreatedBy(pmUser);
        taskA.setAssignee(empUser);
        taskA.setStatus(TaskStatus.TO_DO);

        taskB = new Task();
        taskB.setId(11L);
        taskB.setProject(project);
        taskB.setTitle("Build API");
        taskB.setCreatedBy(pmUser);
        taskB.setAssignee(empUser);
        taskB.setStatus(TaskStatus.IN_REVIEW);
    }

    @Test
    void updateTaskStatus_employeeCannotMarkCompleted() {
        when(taskRepository.findById(11L)).thenReturn(Optional.of(taskB));
        CustomUserDetails empPrincipal = new CustomUserDetails(empUser);

        assertThatThrownBy(() -> taskService.updateTaskStatus(11L, new TaskStatusUpdateRequest(TaskStatus.COMPLETED), empPrincipal))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("COMPLETED");
    }

    @Test
    void updateTaskStatus_blockedWhenPrerequisiteIncomplete() {
        TaskDependency dep = new TaskDependency();
        dep.setId(1L);
        dep.setTask(taskB);
        dep.setDependsOnTask(taskA); // taskA is TO_DO

        when(taskRepository.findById(11L)).thenReturn(Optional.of(taskB));
        when(taskDependencyRepository.findPrerequisitesByTaskId(11L)).thenReturn(List.of(dep));
        CustomUserDetails pmPrincipal = new CustomUserDetails(pmUser);

        assertThatThrownBy(() -> taskService.updateTaskStatus(11L, new TaskStatusUpdateRequest(TaskStatus.COMPLETED), pmPrincipal))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("prerequisite");
    }

    @Test
    void updateTaskStatus_succeedsWhenPrerequisiteCompleted() {
        taskA.setStatus(TaskStatus.COMPLETED);
        TaskDependency dep = new TaskDependency();
        dep.setId(1L);
        dep.setTask(taskB);
        dep.setDependsOnTask(taskA);

        when(taskRepository.findById(11L)).thenReturn(Optional.of(taskB));
        when(taskDependencyRepository.findPrerequisitesByTaskId(11L)).thenReturn(List.of(dep));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        CustomUserDetails pmPrincipal = new CustomUserDetails(pmUser);
        var response = taskService.updateTaskStatus(11L, new TaskStatusUpdateRequest(TaskStatus.COMPLETED), pmPrincipal);

        assertThat(response.status()).isEqualTo(TaskStatus.COMPLETED);
    }

    @Test
    void addDependency_selfDependency_throwsBadRequest() {
        when(taskRepository.findById(10L)).thenReturn(Optional.of(taskA));
        CustomUserDetails pmPrincipal = new CustomUserDetails(pmUser);

        assertThatThrownBy(() -> taskService.addDependency(10L, new TaskDependencyRequest(10L), pmPrincipal))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("itself");
    }

    @Test
    void addDependency_circularDependency_throwsConflict() {
        // Existing: taskA depends on taskB. Now try to make taskB depend on taskA -> cycle!
        TaskDependency existing = new TaskDependency();
        existing.setTask(taskA);
        existing.setDependsOnTask(taskB);

        when(taskRepository.findById(11L)).thenReturn(Optional.of(taskB));
        when(taskRepository.findById(10L)).thenReturn(Optional.of(taskA));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(11L, 10L)).thenReturn(false);
        when(taskDependencyRepository.findPrerequisitesByTaskId(10L)).thenReturn(List.of(existing));

        CustomUserDetails pmPrincipal = new CustomUserDetails(pmUser);

        assertThatThrownBy(() -> taskService.addDependency(11L, new TaskDependencyRequest(10L), pmPrincipal))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Circular dependency");
    }
}
