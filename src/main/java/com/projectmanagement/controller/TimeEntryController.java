package com.projectmanagement.controller;

import com.projectmanagement.dto.time.TimeEntryRequest;
import com.projectmanagement.dto.time.TimeEntryResponse;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.TimeEntryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/time-entries")
@Tag(name = "Time Tracking", description = "Record and query employee working hours")
public class TimeEntryController {

    private final TimeEntryService timeEntryService;

    public TimeEntryController(TimeEntryService timeEntryService) {
        this.timeEntryService = timeEntryService;
    }

    @PostMapping
    @Operation(summary = "Log working hours on a task")
    public ResponseEntity<TimeEntryResponse> logTime(
            @Valid @RequestBody TimeEntryRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(timeEntryService.logTime(request, currentUser));
    }

    @GetMapping
    @Operation(summary = "Query time entries with optional employee, project, task, and date-range filters")
    public ResponseEntity<Page<TimeEntryResponse>> getTimeEntries(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(timeEntryService.getTimeEntries(
                currentUser, employeeId, projectId, taskId, startDate, endDate, pageable));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a time entry")
    public ResponseEntity<Void> deleteTimeEntry(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        timeEntryService.deleteTimeEntry(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
