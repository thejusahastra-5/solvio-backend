
package com.solvio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solvio.entity.Notification;
import com.solvio.entity.User;
import com.solvio.repository.NotificationRepository;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(
            NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // Create notification
    public Notification createNotification(
            User user,
            String title,
            String message,
            String notificationType) {

        Notification notification = new Notification();

        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setNotificationType(notificationType);
        notification.setIsRead(false);

        return notificationRepository.save(notification);
    }

    // Get all user notifications
    public List<Notification> getUserNotifications(User user) {

        return notificationRepository
                .findByUserOrderByCreatedAtDesc(user);
    }

    // Get unread notifications
    public List<Notification> getUnreadNotifications(User user) {

        return notificationRepository
                .findByUserAndIsReadFalseOrderByCreatedAtDesc(user);
    }

    // Get unread notification count
    public long getUnreadCount(User user) {

        return notificationRepository
                .countByUserAndIsReadFalse(user);
    }

    // Mark notification as read
    @Transactional
    public Notification markAsRead(Long notificationId, User user) {

        Notification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() -> new RuntimeException(
                        "Notification not found"));

        if (!notification.getUser().getUserId()
                .equals(user.getUserId())) {

            throw new RuntimeException(
                    "You cannot access this notification");
        }

        notification.setIsRead(true);

        return notificationRepository.save(notification);
    }

    // Mark all notifications as read
    @Transactional
    public int markAllAsRead(User user) {

        return notificationRepository.markAllAsReadByUser(user);
    }

    // Delete notification
    public void deleteNotification(Long notificationId, User user) {

        Notification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() -> new RuntimeException(
                        "Notification not found"));

        if (!notification.getUser().getUserId()
                .equals(user.getUserId())) {

            throw new RuntimeException(
                    "You cannot delete this notification");
        }

        notificationRepository.delete(notification);
    }
}
