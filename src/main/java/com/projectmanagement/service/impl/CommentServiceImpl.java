package com.projectmanagement.service.impl;

import com.projectmanagement.dto.collaboration.CommentRequest;
import com.projectmanagement.dto.collaboration.CommentResponse;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.ResourceNotFoundException;
import com.projectmanagement.notification.NotificationService;
import com.projectmanagement.repository.CommentRepository;
import com.projectmanagement.repository.ProjectMemberRepository;
import com.projectmanagement.repository.TaskRepository;
import com.projectmanagement.repository.UserRepository;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.ActivityLogService;
import com.projectmanagement.service.CommentService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public CommentServiceImpl(
            CommentRepository commentRepository,
            TaskRepository taskRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            ActivityLogService activityLogService,
            NotificationService notificationService) {
        this.commentRepository = commentRepository;
        this.taskRepository = taskRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentResponse> getTaskComments(Long taskId, CustomUserDetails currentUser) {
        Task task = findTaskAndVerifyAccess(taskId, currentUser);
        return commentRepository.findByTaskIdWithAuthor(task.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CommentResponse addComment(Long taskId, CommentRequest request, CustomUserDetails currentUser) {
        Task task = findTaskAndVerifyAccess(taskId, currentUser);
        User author = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Comment comment = new Comment();
        comment.setTask(task);
        comment.setAuthor(author);
        comment.setContent(request.content().trim());

        Comment saved = commentRepository.save(comment);

        activityLogService.record(
                task.getProject(),
                author,
                "COMMENT_ADDED",
                "TASK",
                task.getId(),
                author.getFullName() + " commented on task '" + task.getTitle() + "'"
        );

        // Notify assignee if someone else commented
        if (task.getAssignee() != null && !task.getAssignee().getId().equals(author.getId())) {
            notificationService.notifyUser(
                    task.getAssignee(),
                    NotificationType.COMMENT_ADDED,
                    author.getFullName() + " commented on task: " + task.getTitle(),
                    task.getId(),
                    false,
                    null
            );
        }

        return toResponse(saved);
    }

    private Task findTaskAndVerifyAccess(Long taskId, CustomUserDetails currentUser) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));

        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        boolean isManager = task.getProject().getManager().getId().equals(currentUser.getId());
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(
                task.getProject().getId(), currentUser.getId());
        boolean isAssignee = task.getAssignee() != null && task.getAssignee().getId().equals(currentUser.getId());

        if (!isAdmin && !isManager && !isMember && !isAssignee) {
            throw new AccessDeniedException("You are not authorized to access comments on this task");
        }
        return task;
    }

    private CommentResponse toResponse(Comment c) {
        return new CommentResponse(
                c.getId(),
                c.getTask().getId(),
                c.getAuthor().getId(),
                c.getAuthor().getFullName(),
                c.getContent(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}
