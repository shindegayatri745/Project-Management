package com.projectmanagement.service;

import com.projectmanagement.dto.time.TimeEntryRequest;
import com.projectmanagement.dto.time.TimeEntryResponse;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.BadRequestException;
import com.projectmanagement.repository.ProjectMemberRepository;
import com.projectmanagement.repository.TaskRepository;
import com.projectmanagement.repository.TimeEntryRepository;
import com.projectmanagement.repository.UserRepository;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.impl.TimeEntryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimeEntryServiceTest {

    @Mock private TimeEntryRepository timeEntryRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private TimeEntryServiceImpl timeEntryService;

    private User empUser;
    private Task task;

    @BeforeEach
    void setUp() {
        Role empRole = new Role(RoleName.EMPLOYEE, "Employee");
        empUser = new User();
        empUser.setId(2L);
        empUser.setFullName("Alex Emp");
        empUser.setEmail("emp@test.local");
        empUser.setPasswordHash("hash");
        empUser.setRole(empRole);
        empUser.setActive(true);

        User pmUser = new User();
        pmUser.setId(1L);

        Project project = new Project();
        project.setId(10L);
        project.setName("Portal");
        project.setManager(pmUser);

        task = new Task();
        task.setId(20L);
        task.setProject(project);
        task.setTitle("Implement UI");
        task.setAssignee(empUser);
    }

    @Test
    void logTime_negativeOrEqualDuration_throwsBadRequest() {
        CustomUserDetails principal = new CustomUserDetails(empUser);
        TimeEntryRequest req = new TimeEntryRequest(
                20L, LocalDate.now(), LocalTime.of(14, 0), LocalTime.of(14, 0), "Zero duration");

        assertThatThrownBy(() -> timeEntryService.logTime(req, principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("after start time");
    }

    @Test
    void logTime_validRange_calculatesExactTotalHours() {
        CustomUserDetails principal = new CustomUserDetails(empUser);
        TimeEntryRequest req = new TimeEntryRequest(
                20L, LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(10, 30), "Morning work");

        when(taskRepository.findById(20L)).thenReturn(Optional.of(task));
        when(userRepository.findById(2L)).thenReturn(Optional.of(empUser));
        when(timeEntryRepository.save(any(TimeEntry.class))).thenAnswer(inv -> {
            TimeEntry te = inv.getArgument(0);
            te.setId(99L);
            return te;
        });

        TimeEntryResponse res = timeEntryService.logTime(req, principal);

        assertThat(res.totalHours()).isEqualByComparingTo(new BigDecimal("1.50"));
    }
}
