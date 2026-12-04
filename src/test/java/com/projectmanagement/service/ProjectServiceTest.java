package com.projectmanagement.service;

import com.projectmanagement.dto.project.ProjectRequest;
import com.projectmanagement.dto.project.ProjectResponse;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.BadRequestException;
import com.projectmanagement.exception.ConflictException;
import com.projectmanagement.notification.NotificationService;
import com.projectmanagement.repository.ProjectMemberRepository;
import com.projectmanagement.repository.ProjectRepository;
import com.projectmanagement.repository.TaskRepository;
import com.projectmanagement.repository.UserRepository;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.impl.ProjectServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private UserRepository userRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private ActivityLogService activityLogService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private ProjectServiceImpl projectService;

    private User pmUser;
    private CustomUserDetails pmPrincipal;

    @BeforeEach
    void setUp() {
        Role pmRole = new Role(RoleName.PROJECT_MANAGER, "PM");
        pmUser = new User();
        pmUser.setId(5L);
        pmUser.setFullName("Jordan PM");
        pmUser.setEmail("pm@test.local");
        pmUser.setPasswordHash("hash");
        pmUser.setRole(pmRole);
        pmUser.setActive(true);
        pmPrincipal = new CustomUserDetails(pmUser);
    }

    @Test
    void createProject_invalidEndDate_throwsBadRequest() {
        ProjectRequest req = new ProjectRequest(
                "Bad Dates", "Desc", LocalDate.now(), LocalDate.now().minusDays(2),
                Priority.MEDIUM, ProjectStatus.PLANNING, null);

        assertThatThrownBy(() -> projectService.createProject(req, pmPrincipal))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("end date");
    }

    @Test
    void getProjectById_zeroTasks_returnsZeroProgressWithoutDivisionError() {
        Project project = new Project();
        project.setId(1L);
        project.setName("Empty Project");
        project.setStartDate(LocalDate.now());
        project.setManager(pmUser);

        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(taskRepository.countByProjectId(1L)).thenReturn(0L);
        when(taskRepository.countByProjectIdAndStatus(1L, TaskStatus.COMPLETED)).thenReturn(0L);

        ProjectResponse response = projectService.getProjectById(1L, pmPrincipal);

        assertThat(response.progressPercentage()).isEqualTo(0.0);
        assertThat(response.totalTasks()).isZero();
    }

    @Test
    void deleteProject_withInProgressTasks_throwsConflict() {
        Project project = new Project();
        project.setId(1L);
        project.setName("Active Project");
        project.setManager(pmUser);

        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(taskRepository.countByProjectIdAndStatus(1L, TaskStatus.IN_PROGRESS)).thenReturn(2L);

        assertThatThrownBy(() -> projectService.deleteProject(1L, pmPrincipal))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("IN_PROGRESS");

        verify(projectRepository, never()).delete(any());
    }
}
