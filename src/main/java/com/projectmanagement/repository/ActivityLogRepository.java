package com.projectmanagement.repository;

import com.projectmanagement.entity.ActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    @Query("SELECT a FROM ActivityLog a JOIN FETCH a.actor WHERE a.project.id = :projectId ORDER BY a.createdAt DESC")
    Page<ActivityLog> findByProjectIdWithActor(@Param("projectId") Long projectId, Pageable pageable);

    @Query("SELECT a FROM ActivityLog a JOIN FETCH a.actor ORDER BY a.createdAt DESC")
    Page<ActivityLog> findAllWithActor(Pageable pageable);
}
