package com.projectmanagement.config;

import com.projectmanagement.entity.Role;
import com.projectmanagement.entity.RoleName;
import com.projectmanagement.entity.User;
import com.projectmanagement.repository.RoleRepository;
import com.projectmanagement.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("!test")
public class DataInitializer {

    @Bean
    public CommandLineRunner seedDemoUsers(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            seedUserIfMissing(userRepository, roleRepository, passwordEncoder,
                    "System Administrator", "admin@pm.local", "Admin@123",
                    RoleName.ADMIN, "IT", "Platform Administrator");
            seedUserIfMissing(userRepository, roleRepository, passwordEncoder,
                    "Jordan Patel", "pm@pm.local", "Manager@123",
                    RoleName.PROJECT_MANAGER, "Engineering", "Project Manager");
            seedUserIfMissing(userRepository, roleRepository, passwordEncoder,
                    "Alex Rivera", "employee@pm.local", "Employee@123",
                    RoleName.EMPLOYEE, "Engineering", "Software Engineer");
        };
    }

    private void seedUserIfMissing(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            String fullName,
            String email,
            String rawPassword,
            RoleName roleName,
            String department,
            String designation) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            return;
        }
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setDepartment(department);
        user.setDesignation(designation);
        user.setActive(true);
        userRepository.save(user);
    }
}
