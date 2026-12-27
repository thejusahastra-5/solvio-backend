package com.solvio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.solvio.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    Optional<User> findByEmail(String email);

    List<User> findByFullNameContainingIgnoreCase(String fullName);

    List<User> findByEmailContainingIgnoreCase(String email);

    long countByRole(String role);

    long countByIsActiveTrue();

    long countByIsActiveFalse();

    List<User> findTop10ByOrderByCreatedAtDesc();

    @Query("""
            SELECT u FROM User u
            WHERE (:role IS NULL OR UPPER(u.role) = UPPER(:role))
              AND (:isActive IS NULL OR u.isActive = :isActive)
              AND (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY u.createdAt DESC, u.userId DESC
            """)
    Page<User> searchUsers(
            @Param("role") String role,
            @Param("isActive") Boolean isActive,
            @Param("search") String search,
            Pageable pageable);
}
