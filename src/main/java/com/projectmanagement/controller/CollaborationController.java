package com.projectmanagement.controller;

import com.projectmanagement.dto.collaboration.ActivityLogResponse;
import com.projectmanagement.dto.collaboration.AttachmentResponse;
import com.projectmanagement.dto.collaboration.CommentRequest;
import com.projectmanagement.dto.collaboration.CommentResponse;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.ActivityLogService;
import com.projectmanagement.service.AttachmentService;
import com.projectmanagement.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Collaboration", description = "Task comments, file attachments, and project activity history")
public class CollaborationController {

    private final CommentService commentService;
    private final AttachmentService attachmentService;
    private final ActivityLogService activityLogService;

    public CollaborationController(
            CommentService commentService,
            AttachmentService attachmentService,
            ActivityLogService activityLogService) {
        this.commentService = commentService;
        this.attachmentService = attachmentService;
        this.activityLogService = activityLogService;
    }

    @GetMapping("/tasks/{taskId}/comments")
    @Operation(summary = "List comments for a task")
    public ResponseEntity<List<CommentResponse>> getTaskComments(
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(commentService.getTaskComments(taskId, currentUser));
    }

    @PostMapping("/tasks/{taskId}/comments")
    @Operation(summary = "Add a comment to a task")
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable Long taskId,
            @Valid @RequestBody CommentRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commentService.addComment(taskId, request, currentUser));
    }

    @GetMapping("/tasks/{taskId}/attachments")
    @Operation(summary = "List attachments for a task")
    public ResponseEntity<List<AttachmentResponse>> getTaskAttachments(
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(attachmentService.getTaskAttachments(taskId, currentUser));
    }

    @PostMapping(value = "/tasks/{taskId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload an attachment to a task")
    public ResponseEntity<AttachmentResponse> uploadAttachment(
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(attachmentService.uploadAttachment(taskId, file, currentUser));
    }

    @GetMapping("/attachments/{attachmentId}/download")
    @Operation(summary = "Download an authorized attachment")
    public ResponseEntity<Resource> downloadAttachment(
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        AttachmentService.DownloadedAttachment downloaded =
                attachmentService.downloadAttachment(attachmentId, currentUser);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(downloaded.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + downloaded.originalFileName() + "\"")
                .body(downloaded.resource());
    }

    @GetMapping("/projects/{projectId}/activity")
    @Operation(summary = "Get chronological activity history for a project")
    public ResponseEntity<Page<ActivityLogResponse>> getProjectActivity(
            @PathVariable Long projectId,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(activityLogService.getProjectActivity(projectId, currentUser, pageable));
    }

    @GetMapping("/activity")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get system-wide activity history (ADMIN only)")
    public ResponseEntity<Page<ActivityLogResponse>> getSystemActivity(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(activityLogService.getSystemActivity(pageable));
    }
}
