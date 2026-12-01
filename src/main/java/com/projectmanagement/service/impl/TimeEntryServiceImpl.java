package com.projectmanagement.service.impl;

import com.projectmanagement.dto.time.TimeEntryRequest;
import com.projectmanagement.dto.time.TimeEntryResponse;
import com.projectmanagement.entity.*;
import com.projectmanagement.exception.BadRequestException;
import com.projectmanagement.exception.ResourceNotFoundException;
import com.projectmanagement.repository.ProjectMemberRepository;
import com.projectmanagement.repository.TaskRepository;
import com.projectmanagement.repository.TimeEntryRepository;
import com.projectmanagement.repository.UserRepository;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.TimeEntryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;

@Service
public class TimeEntryServiceImpl implements TimeEntryService {

    private final TimeEntryRepository timeEntryRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;

    public TimeEntryServiceImpl(
            TimeEntryRepository timeEntryRepository,
            TaskRepository taskRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository) {
        this.timeEntryRepository = timeEntryRepository;
        this.taskRepository = taskRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public TimeEntryResponse logTime(TimeEntryRequest request, CustomUserDetails currentUser) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("End time must be after start time");
        }

        long minutes = Duration.between(request.startTime(), request.endTime()).toMinutes();
        if (minutes <= 0) {
            throw new BadRequestException("Duration must be positive");
        }
        BigDecimal totalHours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);

        Task task = taskRepository.findById(request.taskId())
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + request.taskId()));

        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        boolean isManager = task.getProject().getManager().getId().equals(currentUser.getId());
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(
                task.getProject().getId(), currentUser.getId());
        boolean isAssignee = task.getAssignee() != null && task.getAssignee().getId().equals(currentUser.getId());

        if (!isAdmin && !isManager && !isMember && !isAssignee) {
            throw new AccessDeniedException("You are not authorized to log time on this task");
        }

        User employee = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        TimeEntry entry = new TimeEntry();
        entry.setEmployee(employee);
        entry.setProject(task.getProject());
        entry.setTask(task);
        entry.setWorkDate(request.workDate());
        entry.setStartTime(request.startTime());
        entry.setEndTime(request.endTime());
        entry.setTotalHours(totalHours);
        entry.setDescription(request.description());

        return toResponse(timeEntryRepository.save(entry));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TimeEntryResponse> getTimeEntries(
            CustomUserDetails currentUser,
            Long employeeId,
            Long projectId,
            Long taskId,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable) {
        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        Long effectiveEmployeeId = (currentUser.getRole() == RoleName.EMPLOYEE)
                ? currentUser.getId()
                : employeeId;

        return timeEntryRepository.searchTimeEntries(
                        currentUser.getId(),
                        isAdmin,
                        effectiveEmployeeId,
                        projectId,
                        taskId,
                        startDate,
                        endDate,
                        pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public void deleteTimeEntry(Long id, CustomUserDetails currentUser) {
        TimeEntry entry = timeEntryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Time entry not found with id: " + id));
        boolean isAdmin = currentUser.getRole() == RoleName.ADMIN;
        boolean isOwner = entry.getEmployee().getId().equals(currentUser.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("You can only delete your own time entries");
        }
        timeEntryRepository.delete(entry);
    }

    private TimeEntryResponse toResponse(TimeEntry te) {
        return new TimeEntryResponse(
                te.getId(),
                te.getEmployee().getId(),
                te.getEmployee().getFullName(),
                te.getProject().getId(),
                te.getProject().getName(),
                te.getTask().getId(),
                te.getTask().getTitle(),
                te.getWorkDate(),
                te.getStartTime(),
                te.getEndTime(),
                te.getTotalHours(),
                te.getDescription(),
                te.getCreatedAt()
        );
    }
}
