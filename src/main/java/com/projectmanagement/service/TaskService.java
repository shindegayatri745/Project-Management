package com.projectmanagement.service;

import com.projectmanagement.dto.task.*;
import com.projectmanagement.entity.Priority;
import com.projectmanagement.entity.TaskStatus;
import com.projectmanagement.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TaskService {
    Page<TaskResponse> searchTasks(
            CustomUserDetails currentUser,
            Long projectId,
            TaskStatus status,
            Priority priority,
            Long assigneeId,
            String search,
            boolean overdueOnly,
            Pageable pageable);

    TaskResponse getTaskById(Long taskId, CustomUserDetails currentUser);

    TaskResponse createTask(TaskRequest request, CustomUserDetails currentUser);

    TaskResponse updateTask(Long taskId, TaskRequest request, CustomUserDetails currentUser);

    TaskResponse updateTaskStatus(Long taskId, TaskStatusUpdateRequest request, CustomUserDetails currentUser);

    void deleteTask(Long taskId, CustomUserDetails currentUser);

    List<TaskDependencyResponse> getDependencies(Long taskId, CustomUserDetails currentUser);

    TaskDependencyResponse addDependency(Long taskId, TaskDependencyRequest request, CustomUserDetails currentUser);

    void removeDependency(Long taskId, Long dependsOnTaskId, CustomUserDetails currentUser);
}
