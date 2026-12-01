package com.projectmanagement.service;

import com.projectmanagement.dto.auth.AuthResponse;
import com.projectmanagement.dto.auth.LoginRequest;
import com.projectmanagement.dto.auth.RegisterRequest;
import com.projectmanagement.dto.auth.UserSummaryDto;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    UserSummaryDto getCurrentUser(String email);
}
