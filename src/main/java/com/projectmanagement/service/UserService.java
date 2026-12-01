package com.projectmanagement.service;

import com.projectmanagement.dto.auth.UserSummaryDto;
import com.projectmanagement.dto.user.CreateUserRequest;
import com.projectmanagement.dto.user.UpdateUserRequest;
import com.projectmanagement.entity.RoleName;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
    Page<UserSummaryDto> searchUsers(String search, RoleName role, String department, Boolean active, Pageable pageable);
    UserSummaryDto getUserById(Long id);
    UserSummaryDto createUser(CreateUserRequest request);
    UserSummaryDto updateUser(Long id, UpdateUserRequest request);
    UserSummaryDto updateUserStatus(Long id, boolean active);
}
