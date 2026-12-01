package com.projectmanagement.service;

import com.projectmanagement.dto.time.TimeEntryRequest;
import com.projectmanagement.dto.time.TimeEntryResponse;
import com.projectmanagement.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface TimeEntryService {
    TimeEntryResponse logTime(TimeEntryRequest request, CustomUserDetails currentUser);
    Page<TimeEntryResponse> getTimeEntries(
            CustomUserDetails currentUser,
            Long employeeId,
            Long projectId,
            Long taskId,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable);
    void deleteTimeEntry(Long id, CustomUserDetails currentUser);
}
