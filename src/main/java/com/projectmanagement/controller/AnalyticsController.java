package com.projectmanagement.controller;

import com.projectmanagement.dto.analytics.AdminAnalyticsResponse;
import com.projectmanagement.dto.analytics.EmployeeAnalyticsResponse;
import com.projectmanagement.dto.analytics.ProjectAnalyticsResponse;
import com.projectmanagement.security.CustomUserDetails;
import com.projectmanagement.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Analytics", description = "Role-specific dashboard KPIs, progress, workload, and time reporting")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get organization-wide analytics (ADMIN only)")
    public ResponseEntity<AdminAnalyticsResponse> getAdminAnalytics() {
        return ResponseEntity.ok(analyticsService.getAdminAnalytics());
    }

    @GetMapping("/projects/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    @Operation(summary = "Get project-level analytics and employee workload")
    public ResponseEntity<ProjectAnalyticsResponse> getProjectAnalytics(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(analyticsService.getProjectAnalytics(id, currentUser));
    }

    @GetMapping("/employee")
    @Operation(summary = "Get personal employee dashboard analytics")
    public ResponseEntity<EmployeeAnalyticsResponse> getEmployeeAnalytics(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(analyticsService.getEmployeeAnalytics(currentUser));
    }
}
