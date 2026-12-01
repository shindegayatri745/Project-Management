package com.projectmanagement.repository;

import com.projectmanagement.entity.TimeEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface TimeEntryRepository extends JpaRepository<TimeEntry, Long> {

    @Query("""
            SELECT te FROM TimeEntry te
            JOIN FETCH te.employee
            JOIN FETCH te.project
            JOIN FETCH te.task
            WHERE (:isAdmin = TRUE
                   OR te.employee.id = :currentUserId
                   OR te.project.manager.id = :currentUserId)
              AND (:employeeId IS NULL OR te.employee.id = :employeeId)
              AND (:projectId IS NULL OR te.project.id = :projectId)
              AND (:taskId IS NULL OR te.task.id = :taskId)
              AND (:startDate IS NULL OR te.workDate >= :startDate)
              AND (:endDate IS NULL OR te.workDate <= :endDate)
            ORDER BY te.workDate DESC, te.startTime DESC
            """)
    Page<TimeEntry> searchTimeEntries(
            @Param("currentUserId") Long currentUserId,
            @Param("isAdmin") boolean isAdmin,
            @Param("employeeId") Long employeeId,
            @Param("projectId") Long projectId,
            @Param("taskId") Long taskId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(te.totalHours), 0) FROM TimeEntry te
            WHERE (:employeeId IS NULL OR te.employee.id = :employeeId)
              AND (:projectId IS NULL OR te.project.id = :projectId)
              AND (:taskId IS NULL OR te.task.id = :taskId)
              AND (:startDate IS NULL OR te.workDate >= :startDate)
              AND (:endDate IS NULL OR te.workDate <= :endDate)
            """)
    BigDecimal sumHours(
            @Param("employeeId") Long employeeId,
            @Param("projectId") Long projectId,
            @Param("taskId") Long taskId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
