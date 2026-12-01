package com.projectmanagement.repository;

import com.projectmanagement.entity.RoleName;
import com.projectmanagement.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            SELECT u FROM User u
            WHERE (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:roleName IS NULL OR u.role.name = :roleName)
              AND (:department IS NULL OR LOWER(u.department) = LOWER(:department))
              AND (:active IS NULL OR u.active = :active)
            """)
    Page<User> searchUsers(
            @Param("search") String search,
            @Param("roleName") RoleName roleName,
            @Param("department") String department,
            @Param("active") Boolean active,
            Pageable pageable);
}
