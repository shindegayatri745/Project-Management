package com.projectmanagement.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectmanagement.dto.auth.LoginRequest;
import com.projectmanagement.dto.collaboration.CommentRequest;
import com.projectmanagement.dto.project.AddProjectMemberRequest;
import com.projectmanagement.dto.project.ProjectRequest;
import com.projectmanagement.dto.task.TaskRequest;
import com.projectmanagement.dto.time.TimeEntryRequest;
import com.projectmanagement.entity.*;
import com.projectmanagement.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase3IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectMemberRepository projectMemberRepository;
    @Autowired private TaskDependencyRepository taskDependencyRepository;
    @Autowired private CommentRepository commentRepository;
    @Autowired private AttachmentRepository attachmentRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private ActivityLogRepository activityLogRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private TimeEntryRepository timeEntryRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String pmToken;
    private String empToken;
    private String outsiderToken;
    private Long empId;

    @BeforeEach
    void setUp() throws Exception {
        timeEntryRepository.deleteAll();
        notificationRepository.deleteAll();
        activityLogRepository.deleteAll();
        attachmentRepository.deleteAll();
        commentRepository.deleteAll();
        taskDependencyRepository.deleteAll();
        taskRepository.deleteAll();
        projectMemberRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role adminRole = roleRepository.save(new Role(RoleName.ADMIN, "Admin"));
        Role pmRole = roleRepository.save(new Role(RoleName.PROJECT_MANAGER, "PM"));
        Role empRole = roleRepository.save(new Role(RoleName.EMPLOYEE, "Employee"));

        createSeededUser("Admin User", "admin@p3.local", "Admin@123", adminRole);
        createSeededUser("PM User", "pm@p3.local", "Manager@123", pmRole);
        User emp = createSeededUser("Emp User", "emp@p3.local", "Employee@123", empRole);
        empId = emp.getId();
        createSeededUser("Outsider User", "outsider@p3.local", "Outsider@123", empRole);

        adminToken = loginAndGetToken("admin@p3.local", "Admin@123");
        pmToken = loginAndGetToken("pm@p3.local", "Manager@123");
        empToken = loginAndGetToken("emp@p3.local", "Employee@123");
        outsiderToken = loginAndGetToken("outsider@p3.local", "Outsider@123");
    }

    @Test
    void collaborationNotificationsTimeTrackingAndAnalytics_endToEnd() throws Exception {
        // 1. PM creates active project and adds emp
        ProjectRequest projReq = new ProjectRequest(
                "Analytics Suite", "Phase 3 test project", LocalDate.now().minusDays(10), LocalDate.now().plusDays(20),
                Priority.HIGH, ProjectStatus.ACTIVE, null);
        MvcResult projRes = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(projReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long projectId = objectMapper.readTree(projRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AddProjectMemberRequest(empId, "DEV"))))
                .andExpect(status().isCreated());

        // 2. PM creates an overdue task assigned to emp (triggers notification + activity log)
        TaskRequest overdueTaskReq = new TaskRequest(
                projectId, "Overdue Task", "Needs attention", empId, Priority.CRITICAL,
                LocalDate.now().minusDays(5), LocalDate.now().minusDays(1), BigDecimal.valueOf(5));
        MvcResult taskRes = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overdueTaskReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overdue").value(true))
                .andReturn();
        Long taskId = objectMapper.readTree(taskRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Employee checks unread notifications (should be >= 2: project added + task assigned) and marks all read
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));

        mockMvc.perform(patch("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updated").value(2));

        // 4. Employee adds comment; outsider is forbidden
        mockMvc.perform(post("/api/tasks/" + taskId + "/comments")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CommentRequest("Working on this now."))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Working on this now."));

        mockMvc.perform(get("/api/tasks/" + taskId + "/comments")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        // 5. Attachment upload & download + disallowed file type check + outsider forbidden
        MockMultipartFile validFile = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "Sprint notes content".getBytes());
        MvcResult attachRes = mockMvc.perform(multipart("/api/tasks/" + taskId + "/attachments")
                        .file(validFile)
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFileName").value("notes.txt"))
                .andReturn();
        Long attachmentId = objectMapper.readTree(attachRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/attachments/" + attachmentId + "/download")
                        .header("Authorization", "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(content().string("Sprint notes content"));

        mockMvc.perform(get("/api/attachments/" + attachmentId + "/download")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        MockMultipartFile badFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "bad".getBytes());
        mockMvc.perform(multipart("/api/tasks/" + taskId + "/attachments")
                        .file(badFile)
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isBadRequest());

        // 6. Time tracking: valid 2.5h entry + invalid negative duration
        TimeEntryRequest validTime = new TimeEntryRequest(
                taskId, LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(11, 30), "Implemented module");
        mockMvc.perform(post("/api/time-entries")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validTime)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalHours").value(2.5));

        TimeEntryRequest invalidTime = new TimeEntryRequest(
                taskId, LocalDate.now(), LocalTime.of(14, 0), LocalTime.of(12, 0), "Invalid");
        mockMvc.perform(post("/api/time-entries")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidTime)))
                .andExpect(status().isBadRequest());

        // 7. Activity log has recorded actions
        mockMvc.perform(get("/api/projects/" + projectId + "/activity")
                        .header("Authorization", "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").isNumber());

        // 8. Analytics: Admin, Project, and Employee
        mockMvc.perform(get("/api/analytics/admin")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjects").value(1))
                .andExpect(jsonPath("$.overdueTasks").value(1))
                .andExpect(jsonPath("$.totalLoggedHours").value(2.5));

        mockMvc.perform(get("/api/analytics/projects/" + projectId)
                        .header("Authorization", "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTasks").value(1))
                .andExpect(jsonPath("$.overdueTasks").value(1))
                .andExpect(jsonPath("$.employeeWorkload[0].activeTasksCount").value(1));

        mockMvc.perform(get("/api/analytics/employee")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssignedTasks").value(1))
                .andExpect(jsonPath("$.totalLoggedHours").value(2.5));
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
