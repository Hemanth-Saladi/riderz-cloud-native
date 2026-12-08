package com.riderz.notificationservice;

import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.model.NotificationStatus;
import com.riderz.notificationservice.model.NotificationType;
import com.riderz.notificationservice.service.EmailService;
import com.riderz.notificationservice.service.NotificationClaimService;
import com.riderz.notificationservice.service.NotificationDeliveryScheduler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationDeliverySchedulerTests {

    @Mock
    private NotificationClaimService claimService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationDeliveryScheduler scheduler;

    private Notification notification;

    private final String claimToken = "test-claim-token";

    @BeforeEach
    void setUp() {

        notification = new Notification();

        notification.setId("scheduler-test-id");
        notification.setIdempotencyKey("scheduler-test-key");
        notification.setEventId("scheduler-test-event");
        notification.setRecipientEmail("test@example.com");
        notification.setRecipientName("Test Recipient");
        notification.setType(NotificationType.WELCOME);
        notification.setSubject("Test subject");
        notification.setMessage("Test message");

        notification.setStatus(NotificationStatus.PROCESSING);
        notification.setAttempts(1);
        notification.setClaimToken(claimToken);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setClaimedAt(LocalDateTime.now());
    }

    @Test
    void shouldMarkNotificationAsSentWhenEmailSucceeds() {

        when(claimService.claimNextDueNotification())
                .thenReturn(notification)
                .thenReturn(null);

        when(claimService.markAsSent(
                notification.getId(),
                claimToken
        )).thenReturn(true);

        scheduler.processPendingNotifications();

        verify(emailService).sendEmail(
                "test@example.com",
                "Test subject",
                "Test message"
        );

        verify(claimService).markAsSent(
                notification.getId(),
                claimToken
        );

        verify(claimService, never()).markAsFailed(
                anyString(),
                anyString(),
                anyInt(),
                anyString()
        );
    }

    @Test
    void shouldScheduleFailureWhenEmailFails() {

        when(claimService.claimNextDueNotification())
                .thenReturn(notification)
                .thenReturn(null);

        doThrow(new RuntimeException("SMTP connection failed"))
                .when(emailService)
                .sendEmail(
                        "test@example.com",
                        "Test subject",
                        "Test message"
                );

        when(claimService.markAsFailed(
                notification.getId(),
                claimToken,
                1,
                "SMTP connection failed"
        )).thenReturn(true);

        scheduler.processPendingNotifications();

        verify(claimService).markAsFailed(
                notification.getId(),
                claimToken,
                1,
                "SMTP connection failed"
        );

        verify(claimService, never()).markAsSent(
                anyString(),
                anyString()
        );
    }

    @Test
    void shouldNotUpdateNotificationWhenClaimWasLost() {

        when(claimService.claimNextDueNotification())
                .thenReturn(notification)
                .thenReturn(null);

        when(claimService.markAsSent(
                notification.getId(),
                claimToken
        )).thenReturn(false);

        scheduler.processPendingNotifications();

        verify(emailService).sendEmail(
                "test@example.com",
                "Test subject",
                "Test message"
        );

        verify(claimService).markAsSent(
                notification.getId(),
                claimToken
        );

        verify(claimService, never()).markAsFailed(
                anyString(),
                anyString(),
                anyInt(),
                anyString()
        );
    }
}
