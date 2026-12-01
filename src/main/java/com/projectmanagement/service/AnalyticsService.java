package com.projectmanagement.service;

import com.projectmanagement.dto.analytics.AdminAnalyticsResponse;
import com.projectmanagement.dto.analytics.EmployeeAnalyticsResponse;
import com.projectmanagement.dto.analytics.ProjectAnalyticsResponse;
import com.projectmanagement.security.CustomUserDetails;

public interface AnalyticsService {
    AdminAnalyticsResponse getAdminAnalytics();
    ProjectAnalyticsResponse getProjectAnalytics(Long projectId, CustomUserDetails currentUser);
    EmployeeAnalyticsResponse getEmployeeAnalytics(CustomUserDetails currentUser);
}
