package com.projectmanagement.service;

import com.projectmanagement.dto.project.AddProjectMemberRequest;
import com.projectmanagement.dto.project.ProjectMemberResponse;
import com.projectmanagement.dto.project.ProjectRequest;
import com.projectmanagement.dto.project.ProjectResponse;
import com.projectmanagement.entity.Priority;
import com.projectmanagement.entity.ProjectStatus;
import com.projectmanagement.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProjectService {
    Page<ProjectResponse> getProjects(CustomUserDetails currentUser, String search, ProjectStatus status, Priority priority, Pageable pageable);
    ProjectResponse getProjectById(Long projectId, CustomUserDetails currentUser);
    ProjectResponse createProject(ProjectRequest request, CustomUserDetails currentUser);
    ProjectResponse updateProject(Long projectId, ProjectRequest request, CustomUserDetails currentUser);
    void deleteProject(Long projectId, CustomUserDetails currentUser);
    List<ProjectMemberResponse> getMembers(Long projectId, CustomUserDetails currentUser);
    ProjectMemberResponse addMember(Long projectId, AddProjectMemberRequest request, CustomUserDetails currentUser);
    void removeMember(Long projectId, Long userId, CustomUserDetails currentUser);
}
