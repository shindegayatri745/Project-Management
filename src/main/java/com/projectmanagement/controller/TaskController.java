package com.projectmanagement.controller;

import com.projectmanagement.dto.task.*;
import com.projectmanagement.entity.Priority;
import com.projectmanagement.entity.TaskStatus;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@Tag(name = "Tasks", description = "Task management, Kanban status updates, and dependency endpoints")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    @Operation(summary = "Search and filter accessible tasks (supports Kanban board & overdue filter)")
    public ResponseEntity<Page<TaskResponse>> searchTasks(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean overdueOnly,
            @PageableDefault(size = 50, sort = "dueDate") Pageable pageable) {
        return ResponseEntity.ok(taskService.searchTasks(
                currentUser, projectId, status, priority, assigneeId, search, overdueOnly, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get task details including prerequisite dependencies")
    public ResponseEntity<TaskResponse> getTaskById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(taskService.getTaskById(id, currentUser));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    @Operation(summary = "Create a new task in a project")
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(request, currentUser));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    @Operation(summary = "Update task details, priority, deadline, or assignee")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(taskService.updateTask(id, request, currentUser));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update task status (Kanban drag-and-drop & workflow validation)")
    public ResponseEntity<TaskResponse> updateTaskStatus(
            @PathVariable Long id,
            @Valid @RequestBody TaskStatusUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(taskService.updateTaskStatus(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    @Operation(summary = "Delete a task")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        taskService.deleteTask(id, currentUser);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/dependencies")
    @Operation(summary = "List prerequisite dependencies for a task")
    public ResponseEntity<List<TaskDependencyResponse>> getDependencies(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(taskService.getDependencies(id, currentUser));
    }

    @PostMapping("/{id}/dependencies")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    @Operation(summary = "Add a prerequisite dependency (with circular dependency prevention)")
    public ResponseEntity<TaskDependencyResponse> addDependency(
            @PathVariable Long id,
            @Valid @RequestBody TaskDependencyRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.addDependency(id, request, currentUser));
    }

    @DeleteMapping("/{id}/dependencies/{dependsOnTaskId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    @Operation(summary = "Remove a prerequisite dependency")
    public ResponseEntity<Void> removeDependency(
            @PathVariable Long id,
            @PathVariable Long dependsOnTaskId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        taskService.removeDependency(id, dependsOnTaskId, currentUser);
        return ResponseEntity.noContent().build();
    }
}
