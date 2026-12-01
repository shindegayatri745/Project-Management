package com.projectmanagement.repository;

import com.projectmanagement.entity.TaskDependency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskDependencyRepository extends JpaRepository<TaskDependency, Long> {

    @Query("SELECT td FROM TaskDependency td JOIN FETCH td.dependsOnTask WHERE td.task.id = :taskId")
    List<TaskDependency> findPrerequisitesByTaskId(@Param("taskId") Long taskId);

    List<TaskDependency> findByDependsOnTaskId(Long dependsOnTaskId);

    boolean existsByTaskIdAndDependsOnTaskId(Long taskId, Long dependsOnTaskId);

    Optional<TaskDependency> findByTaskIdAndDependsOnTaskId(Long taskId, Long dependsOnTaskId);
}
