package com.projectmanagement.service.impl;

import com.projectmanagement.dto.collaboration.AttachmentResponse;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.BadRequestException;
import com.projectmanagement.exception.ResourceNotFoundException;
import com.projectmanagement.repository.AttachmentRepository;
import com.projectmanagement.repository.ProjectMemberRepository;
import com.projectmanagement.repository.TaskRepository;
import com.projectmanagement.repository.UserRepository;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.ActivityLogService;
import com.projectmanagement.service.AttachmentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AttachmentServiceImpl implements AttachmentService {

    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "png", "jpg", "jpeg", "txt", "csv", "doc", "docx", "xls", "xlsx", "zip"
    );

    private final AttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;
    private final Path uploadRoot;

    public AttachmentServiceImpl(
            AttachmentRepository attachmentRepository,
            TaskRepository taskRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            ActivityLogService activityLogService,
            @Value("${app.upload.dir:./uploads}") String uploadDir) throws IOException {
        this.attachmentRepository = attachmentRepository;
        this.taskRepository = taskRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.activityLogService = activityLogService;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadRoot);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttachmentResponse> getTaskAttachments(Long taskId, CustomUserDetails currentUser) {
        Task task = findTaskAndVerifyAccess(taskId, currentUser);
        return attachmentRepository.findByTaskIdWithUploader(task.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public AttachmentResponse uploadAttachment(Long taskId, MultipartFile file, CustomUserDetails currentUser) {
        Task task = findTaskAndVerifyAccess(taskId, currentUser);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File must not be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("File size exceeds maximum allowed limit of 10MB");
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        if (originalName.contains("..")) {
            throw new BadRequestException("Invalid file name");
        }

        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("File type '." + extension + "' is not allowed");
        }

        String storedName = UUID.randomUUID() + "." + extension;
        Path targetPath = uploadRoot.resolve(storedName).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid storage path");
        }

        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new RuntimeException("Failed to store uploaded file", ex);
        }

        User uploader = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Attachment attachment = new Attachment();
        attachment.setTask(task);
        attachment.setUploadedBy(uploader);
        attachment.setOriginalFileName(originalName);
        attachment.setStoredFileName(storedName);
        attachment.setContentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
        attachment.setFileSize(file.getSize());

        Attachment saved = attachmentRepository.save(attachment);

        activityLogService.record(
                task.getProject(),
                uploader,
                "ATTACHMENT_UPLOADED",
                "TASK",
                task.getId(),
                uploader.getFullName() + " uploaded '" + originalName + "' to task '" + task.getTitle() + "'"
        );

        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedAttachment downloadAttachment(Long attachmentId, CustomUserDetails currentUser) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found with id: " + attachmentId));
        verifyTaskAccess(attachment.getTask(), currentUser);

        Path filePath = uploadRoot.resolve(attachment.getStoredFileName()).normalize();
        if (!filePath.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid attachment path");
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Attachment file not found on storage");
            }
            return new DownloadedAttachment(resource, attachment.getOriginalFileName(), attachment.getContentType());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Attachment file not found");
        }
    }

    private Task findTaskAndVerifyAccess(Long taskId, CustomUserDetails currentUser) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
        verifyTaskAccess(task, currentUser);
        return task;
    }

    private void verifyTaskAccess(Task task, CustomUserDetails currentUser) {
        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        boolean isManager = task.getProject().getManager().getId().equals(currentUser.getId());
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(
                task.getProject().getId(), currentUser.getId());
        boolean isAssignee = task.getAssignee() != null && task.getAssignee().getId().equals(currentUser.getId());

        if (!isAdmin && !isManager && !isMember && !isAssignee) {
            throw new AccessDeniedException("You are not authorized to access attachments for this task");
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase();
    }

    private AttachmentResponse toResponse(Attachment a) {
        return new AttachmentResponse(
                a.getId(),
                a.getTask().getId(),
                a.getUploadedBy().getId(),
                a.getUploadedBy().getFullName(),
                a.getOriginalFileName(),
                a.getContentType(),
                a.getFileSize(),
                a.getUploadedAt()
        );
    }
}
