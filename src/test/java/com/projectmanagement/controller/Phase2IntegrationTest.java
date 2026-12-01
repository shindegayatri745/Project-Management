package com.projectmanagement.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectmanagement.dto.auth.LoginRequest;
import com.projectmanagement.dto.project.AddProjectMemberRequest;
import com.projectmanagement.dto.project.ProjectRequest;
import com.projectmanagement.dto.task.TaskDependencyRequest;
import com.projectmanagement.dto.task.TaskRequest;
import com.projectmanagement.dto.task.TaskStatusUpdateRequest;
import com.projectmanagement.dto.user.CreateUserRequest;
import com.projectmanagement.entity.*;
import com.projectmanagement.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase2IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String pmToken;
    private String empToken;
    private Long empId;

    @BeforeEach
    void setUp() throws Exception {
        taskRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role adminRole = roleRepository.save(new Role(RoleName.ADMIN, "Admin"));
        Role pmRole = roleRepository.save(new Role(RoleName.PROJECT_MANAGER, "PM"));
        Role empRole = roleRepository.save(new Role(RoleName.EMPLOYEE, "Employee"));

        createSeededUser("Admin User", "admin@p2.local", "Admin@123", adminRole);
        createSeededUser("PM User", "pm@p2.local", "Manager@123", pmRole);
        User emp = createSeededUser("Emp User", "emp@p2.local", "Employee@123", empRole);
        empId = emp.getId();

        adminToken = loginAndGetToken("admin@p2.local", "Admin@123");
        pmToken = loginAndGetToken("pm@p2.local", "Manager@123");
        empToken = loginAndGetToken("emp@p2.local", "Employee@123");
    }

    @Test
    void fullPhase2Workflow_usersProjectsTasksDependenciesKanban() throws Exception {
        // 1. Employee cannot create users
        CreateUserRequest newEmp = new CreateUserRequest(
                "New Hire", "newhire@p2.local", "Secret123", RoleName.EMPLOYEE, "QA", "Tester");
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newEmp)))
                .andExpect(status().isForbidden());

        // 2. Admin creates user
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newEmp)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("newhire@p2.local"));

        // 3. PM creates project
        ProjectRequest projReq = new ProjectRequest(
                "Enterprise Portal", "Build portal", LocalDate.now(), LocalDate.now().plusDays(30),
                Priority.HIGH, ProjectStatus.ACTIVE, null);
        MvcResult projRes = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(projReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.progressPercentage").value(0.0))
                .andReturn();
        Long projectId = objectMapper.readTree(projRes.getResponse().getContentAsString()).get("id").asLong();

        // 4. PM adds employee to project
        mockMvc.perform(post("/api/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AddProjectMemberRequest(empId, "DEVELOPER"))))
                .andExpect(status().isCreated());

        // 5. PM creates Task A and Task B (both assigned to employee)
        TaskRequest taskAReq = new TaskRequest(projectId, "Task A", "First", empId, Priority.HIGH,
                LocalDate.now(), LocalDate.now().plusDays(5), BigDecimal.valueOf(4));
        MvcResult taskARes = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskAReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long taskAId = objectMapper.readTree(taskARes.getResponse().getContentAsString()).get("id").asLong();

        TaskRequest taskBReq = new TaskRequest(projectId, "Task B", "Second", empId, Priority.MEDIUM,
                LocalDate.now(), LocalDate.now().plusDays(10), BigDecimal.valueOf(6));
        MvcResult taskBRes = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskBReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long taskBId = objectMapper.readTree(taskBRes.getResponse().getContentAsString()).get("id").asLong();

        // 6. PM sets Task B depends on Task A
        mockMvc.perform(post("/api/tasks/" + taskBId + "/dependencies")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskDependencyRequest(taskAId))))
                .andExpect(status().isCreated());

        // 7. Employee cannot start Task B while Task A is TO_DO (409 Conflict)
        mockMvc.perform(patch("/api/tasks/" + taskBId + "/status")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskStatusUpdateRequest(TaskStatus.IN_PROGRESS))))
                .andExpect(status().isConflict());

        // 8. Employee moves Task A to IN_PROGRESS -> IN_REVIEW, PM marks Task A COMPLETED
        mockMvc.perform(patch("/api/tasks/" + taskAId + "/status")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskStatusUpdateRequest(TaskStatus.IN_PROGRESS))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/tasks/" + taskAId + "/status")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskStatusUpdateRequest(TaskStatus.COMPLETED))))
                .andExpect(status().isOk());

        // 9. Now Employee can move Task B to IN_PROGRESS, and Project progress is 50%
        mockMvc.perform(patch("/api/tasks/" + taskBId + "/status")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskStatusUpdateRequest(TaskStatus.IN_PROGRESS))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(get("/api/projects/" + projectId)
                        .header("Authorization", "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercentage").value(50.0));
    }

    private User createSeededUser(String name, String email, String rawPass, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setRole(role);
        u.setActive(true);
        return userRepository.save(u);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
