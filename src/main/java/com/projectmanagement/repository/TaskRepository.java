package com.projectmanagement.repository;

import com.projectmanagement.entity.Priority;
import com.projectmanagement.entity.Task;
import com.projectmanagement.entity.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface TaskRepository extends JpaRepository<Task, Long> {

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, TaskStatus status);

    @Query("""
            SELECT DISTINCT t FROM Task t
            JOIN t.project p
            LEFT JOIN ProjectMember pm ON pm.project.id = p.id
            WHERE (:isAdmin = TRUE OR p.manager.id = :userId OR pm.user.id = :userId OR t.assignee.id = :userId)
              AND (:projectId IS NULL OR p.id = :projectId)
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:assigneeId IS NULL OR t.assignee.id = :assigneeId)
              AND (:search IS NULL OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:overdueOnly = FALSE OR (t.dueDate IS NOT NULL AND t.dueDate < :today AND t.status <> com.projectmanagement.entity.TaskStatus.COMPLETED))
            """)
    Page<Task> searchAccessibleTasks(
            @Param("userId") Long userId,
            @Param("isAdmin") boolean isAdmin,
            @Param("projectId") Long projectId,
            @Param("status") TaskStatus status,
            @Param("priority") Priority priority,
            @Param("assigneeId") Long assigneeId,
            @Param("search") String search,
            @Param("overdueOnly") boolean overdueOnly,
            @Param("today") LocalDate today,
            Pageable pageable);
}
