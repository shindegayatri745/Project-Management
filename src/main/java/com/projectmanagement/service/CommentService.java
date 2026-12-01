package com.projectmanagement.service;

import com.projectmanagement.dto.collaboration.CommentRequest;
import com.projectmanagement.dto.collaboration.CommentResponse;
import com.projectmanagement.security.CustomUserDetails;

import java.util.List;

public interface CommentService {
    List<CommentResponse> getTaskComments(Long taskId, CustomUserDetails currentUser);
    CommentResponse addComment(Long taskId, CommentRequest request, CustomUserDetails currentUser);
}
