package com.projectmanagement.repository;

import com.projectmanagement.entity.Priority;
import com.projectmanagement.entity.Project;
import com.projectmanagement.entity.ProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("""
            SELECT DISTINCT p FROM Project p
            LEFT JOIN ProjectMember pm ON pm.project.id = p.id
            WHERE (:isAdmin = TRUE OR p.manager.id = :userId OR pm.user.id = :userId)
              AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:status IS NULL OR p.status = :status)
              AND (:priority IS NULL OR p.priority = :priority)
            """)
    Page<Project> findAccessibleProjects(
            @Param("userId") Long userId,
            @Param("isAdmin") boolean isAdmin,
            @Param("search") String search,
            @Param("status") ProjectStatus status,
            @Param("priority") Priority priority,
            Pageable pageable);
}
