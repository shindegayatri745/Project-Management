package com.projectmanagement.service;

import com.projectmanagement.dto.collaboration.AttachmentResponse;
import com.projectmanagement.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AttachmentService {

    record DownloadedAttachment(Resource resource, String originalFileName, String contentType) {}

    List<AttachmentResponse> getTaskAttachments(Long taskId, CustomUserDetails currentUser);

    AttachmentResponse uploadAttachment(Long taskId, MultipartFile file, CustomUserDetails currentUser);

    DownloadedAttachment downloadAttachment(Long attachmentId, CustomUserDetails currentUser);
}
