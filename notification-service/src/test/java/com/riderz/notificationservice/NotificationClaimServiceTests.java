package com.riderz.notificationservice;

import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.model.NotificationStatus;
import com.riderz.notificationservice.model.NotificationType;
import com.riderz.notificationservice.repository.NotificationRepository;
import com.riderz.notificationservice.service.NotificationClaimService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "riderz.notifications.delivery.enabled=false"
})
class NotificationClaimServiceTests {

    @Autowired
    private NotificationClaimService claimService;

    @Autowired
    private NotificationRepository notificationRepository;

    private final List<String> testNotificationKeys =
            new ArrayList<>();

    @AfterEach
    void cleanUpTestNotifications() {

        for (String key : testNotificationKeys) {
            notificationRepository
                    .findByIdempotencyKey(key)
                    .ifPresent(notificationRepository::delete);
        }

        testNotificationKeys.clear();
    }

    @Test
    void shouldClaimDueNotificationOnlyOnce() {

        Notification notification = createNotification(
                NotificationStatus.PENDING,
                LocalDateTime.now(),
                null
        );

        notificationRepository.save(notification);

        Notification claimed =
                claimService.claimNextDueNotification();

        assertNotNull(claimed);
        assertEquals(
                notification.getId(),
                claimed.getId()
        );
        assertEquals(
                NotificationStatus.PROCESSING,
                claimed.getStatus()
        );
        assertEquals(1, claimed.getAttempts());
        assertNotNull(claimed.getClaimedAt());

        Notification secondClaim =
                claimService.claimNextDueNotification();

        assertNull(
                secondClaim,
                "The same notification must not be claimed twice."
        );
    }

    @Test
    void shouldReclaimNotificationAfterLeaseExpires() {

        Notification notification = createNotification(
                NotificationStatus.PROCESSING,
                LocalDateTime.now().minusMinutes(10),
                LocalDateTime.now().minusMinutes(10)
        );

        notification.setAttempts(1);
        notificationRepository.save(notification);

        Notification reclaimed =
                claimService.claimNextDueNotification();

        assertNotNull(reclaimed);
        assertEquals(
                notification.getId(),
                reclaimed.getId()
        );
        assertEquals(
                NotificationStatus.PROCESSING,
                reclaimed.getStatus()
        );
        assertEquals(2, reclaimed.getAttempts());

        assertTrue(
                reclaimed.getClaimedAt().isAfter(
                        LocalDateTime.now().minusMinutes(1)
                )
        );
    }

    @Test
    void shouldRejectUpdatesFromPreviousClaimOwner() {

        Notification notification = createNotification(
                NotificationStatus.PROCESSING,
                LocalDateTime.now().minusMinutes(10),
                LocalDateTime.now().minusMinutes(10)
        );

        notification.setAttempts(1);
        notification.setClaimedAt(
                LocalDateTime.now().minusMinutes(10)
        );
        notification.setClaimToken("old-worker-token");

        notificationRepository.save(notification);

        Notification reclaimed =
                claimService.claimNextDueNotification();

        assertNotNull(reclaimed);

        assertNotEquals(
                "old-worker-token",
                reclaimed.getClaimToken()
        );

        assertFalse(
                claimService.markAsSent(
                        notification.getId(),
                        "old-worker-token"
                ),
                "The previous worker must not update a reclaimed notification."
        );

        assertTrue(
                claimService.markAsSent(
                        notification.getId(),
                        reclaimed.getClaimToken()
                ),
                "The current worker should be able to mark it as sent."
        );

        Notification stored = notificationRepository
                .findById(notification.getId())
                .orElseThrow();

        assertEquals(
                NotificationStatus.SENT,
                stored.getStatus()
        );

        assertNull(stored.getClaimToken());
    }

    private Notification createNotification(
            NotificationStatus status,
            LocalDateTime nextAttemptAt,
            LocalDateTime claimedAt) {

        Notification notification = new Notification();

        String idempotencyKey =
                "claim-test:" + UUID.randomUUID();

        notification.setIdempotencyKey(idempotencyKey);
        testNotificationKeys.add(idempotencyKey);

        notification.setEventId("claim-test-event");
        notification.setRecipientEmail("test@example.com");
        notification.setRecipientName("Test Recipient");
        notification.setType(NotificationType.WELCOME);
        notification.setSubject("Claim test");
        notification.setMessage("Testing notification claiming.");

        notification.setStatus(status);
        notification.setAttempts(0);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setNextAttemptAt(nextAttemptAt);
        notification.setClaimedAt(claimedAt);

        return notification;
    }
}
