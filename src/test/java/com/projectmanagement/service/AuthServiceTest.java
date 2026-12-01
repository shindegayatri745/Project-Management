package com.projectmanagement.service;

import com.projectmanagement.dto.auth.AuthResponse;
import com.projectmanagement.dto.auth.LoginRequest;
import com.projectmanagement.dto.auth.RegisterRequest;
import com.projectmanagement.entity.Role;
import com.projectmanagement.entity.RoleName;
import com.projectmanagement.entity.User;
import com.projectmanagement.exception.DuplicateResourceException;
import com.projectmanagement.repository.RoleRepository;
import com.projectmanagement.repository.UserRepository;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.security.JwtService;
import com.projectmanagement.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private Role employeeRole;
    private User savedUser;

    @BeforeEach
    void setUp() {
        employeeRole = new Role(RoleName.EMPLOYEE, "Employee");
        employeeRole.setId(3L);

        savedUser = new User();
        savedUser.setId(10L);
        savedUser.setFullName("Jane Doe");
        savedUser.setEmail("jane@pm.local");
        savedUser.setPasswordHash("encoded-hash");
        savedUser.setRole(employeeRole);
        savedUser.setDepartment("Engineering");
        savedUser.setDesignation("Developer");
        savedUser.setActive(true);
    }

    @Test
    void register_success_returnsJwtAndEmployeeRole() {
        RegisterRequest request = new RegisterRequest(
                "Jane Doe", "Jane@PM.local", "Secret123", "Engineering", "Developer");

        when(userRepository.existsByEmailIgnoreCase("Jane@PM.local")).thenReturn(false);
        when(roleRepository.findByName(RoleName.EMPLOYEE)).thenReturn(Optional.of(employeeRole));
        when(passwordEncoder.encode("Secret123")).thenReturn("encoded-hash");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtService.generateToken(any(CustomUserDetails.class))).thenReturn("mock-jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("mock-jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("jane@pm.local");
        assertThat(response.user().role()).isEqualTo(RoleName.EMPLOYEE);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateEmail_throwsConflictException() {
        RegisterRequest request = new RegisterRequest(
                "Jane Doe", "jane@pm.local", "Secret123", "Engineering", "Developer");
        when(userRepository.existsByEmailIgnoreCase("jane@pm.local")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");

        verify(userRepository, never()).save(any());
    }

    @Test
    void login_success_returnsJwtToken() {
        LoginRequest request = new LoginRequest("jane@pm.local", "Secret123");
        CustomUserDetails principal = new CustomUserDetails(savedUser);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(userRepository.findByEmailIgnoreCase("jane@pm.local")).thenReturn(Optional.of(savedUser));
        when(jwtService.generateToken(principal)).thenReturn("mock-jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("mock-jwt-token");
        assertThat(response.user().fullName()).isEqualTo("Jane Doe");
    }
}
