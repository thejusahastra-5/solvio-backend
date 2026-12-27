
package com.solvio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.solvio.entity.Notification;
import com.solvio.entity.User;
import com.solvio.repository.NotificationRepository;
import com.solvio.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void shouldCreateNotificationSuccessfully() {

        // Arrange: Create test customer
        User user = new User();
        user.setUserId(12L);
        user.setFullName("SOLVIO Test Customer 16");
        user.setEmail("solvio.customer16@gmail.com");
        user.setRole("CUSTOMER");

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act: Create notification
        Notification result = notificationService.createNotification(
                user,
                "Test Notification",
                "This is a notification testing message.",
                "BOOKING"
        );

        // Assert: Verify notification details
        assertSame(user, result.getUser());
        assertEquals("Test Notification", result.getTitle());
        assertEquals(
                "This is a notification testing message.",
                result.getMessage()
        );
        assertEquals("BOOKING", result.getNotificationType());
        assertFalse(result.getIsRead());

        // Verify repository save was called
        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository).save(captor.capture());

        assertEquals("Test Notification", captor.getValue().getTitle());
    }
}
