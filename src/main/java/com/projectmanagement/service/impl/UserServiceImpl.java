package com.projectmanagement.service.impl;

import com.projectmanagement.dto.auth.UserSummaryDto;
import com.projectmanagement.dto.user.CreateUserRequest;
import com.projectmanagement.dto.user.UpdateUserRequest;
import com.projectmanagement.entity.Role;
import com.projectmanagement.entity.RoleName;
import com.projectmanagement.entity.User;
import com.projectmanagement.exception.DuplicateResourceException;
import com.projectmanagement.exception.ResourceNotFoundException;
import com.projectmanagement.repository.RoleRepository;
import com.projectmanagement.repository.UserRepository;
import com.projectmanagement.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserSummaryDto> searchUsers(
            String search,
            RoleName role,
            String department,
            Boolean active,
            Pageable pageable) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        String normalizedDept = (department == null || department.isBlank()) ? null : department.trim();
        return userRepository.searchUsers(normalizedSearch, role, normalizedDept, active, pageable)
                .map(this::toSummaryDto);
    }

    @Override
    @Transactional(readOnly = true)
    public UserSummaryDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return toSummaryDto(user);
    }

    @Override
    @Transactional
    public UserSummaryDto createUser(CreateUserRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        Role role = roleRepository.findByName(request.role())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + request.role()));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setDepartment(request.department());
        user.setDesignation(request.designation());
        user.setActive(true);

        return toSummaryDto(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserSummaryDto updateUser(Long id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        Role role = roleRepository.findByName(request.role())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + request.role()));

        user.setFullName(request.fullName().trim());
        user.setRole(role);
        user.setDepartment(request.department());
        user.setDesignation(request.designation());

        return toSummaryDto(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserSummaryDto updateUserStatus(Long id, boolean active) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setActive(active);
        return toSummaryDto(userRepository.save(user));
    }

    private UserSummaryDto toSummaryDto(User user) {
        return new UserSummaryDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().getName(),
                user.getDepartment(),
                user.getDesignation(),
                user.isActive()
        );
    }
}
