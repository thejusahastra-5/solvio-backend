
package com.solvio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.solvio.entity.Notification;
import com.solvio.entity.User;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    // Get all notifications of a particular user
    List<Notification> findByUserOrderByCreatedAtDesc(User user);

    // Get unread notifications of a particular user
    List<Notification> findByUserAndIsReadFalseOrderByCreatedAtDesc(User user);

    // Count unread notifications
    long countByUserAndIsReadFalse(User user);

    // Mark all unread notifications as read for a particular user
    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.isRead = true
            WHERE n.user = :user
            AND n.isRead = false
            """)
    int markAllAsReadByUser(@Param("user") User user);
}
