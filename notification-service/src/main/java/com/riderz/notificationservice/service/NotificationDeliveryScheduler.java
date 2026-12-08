package com.riderz.notificationservice.service;

import com.riderz.notificationservice.model.Notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@ConditionalOnProperty(
        name = "riderz.notifications.delivery.enabled",
        havingValue = "true",
        matchIfMissing = true
)

@Component
public class NotificationDeliveryScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(NotificationDeliveryScheduler.class);

    private static final int MAX_BATCH_SIZE = 20;

    private final NotificationClaimService claimService;
    private final EmailService emailService;

    public NotificationDeliveryScheduler(
            NotificationClaimService claimService,
            EmailService emailService) {

        this.claimService = claimService;
        this.emailService = emailService;
    }

    @Scheduled(fixedDelay = 5000)
    public void processPendingNotifications() {

        for (int i = 0; i < MAX_BATCH_SIZE; i++) {

            Notification notification =
                    claimService.claimNextDueNotification();

            if (notification == null) {
                return;
            }

            deliver(notification);
        }
    }

    private void deliver(Notification notification) {

        String notificationId = notification.getId();
        String claimToken = notification.getClaimToken();

        try {

            emailService.sendEmail(
                    notification.getRecipientEmail(),
                    notification.getSubject(),
                    notification.getMessage()
            );

            boolean updated = claimService.markAsSent(
                    notificationId,
                    claimToken
            );

            if (!updated) {
                logger.warn(
                        "Email sent, but notification claim was lost before SENT update. ID: {}",
                        notificationId
                );
                return;
            }

            logger.info(
                    "Notification email sent. ID: {}",
                    notificationId
            );

        } catch (Exception exception) {

            String errorMessage = exception.getMessage();

            if (errorMessage == null || errorMessage.isBlank()) {
                errorMessage = exception.getClass().getSimpleName();
            }

            if (errorMessage.length() > 1000) {
                errorMessage = errorMessage.substring(0, 1000);
            }

            boolean updated = claimService.markAsFailed(
                    notificationId,
                    claimToken,
                    notification.getAttempts(),
                    errorMessage
            );

            if (!updated) {
                logger.warn(
                        "Email failed, but notification claim was lost before FAILED update. ID: {}",
                        notificationId
                );
                return;
            }

            logger.warn(
                    "Notification delivery failed. ID: {}, Attempt: {}, Reason: {}",
                    notificationId,
                    notification.getAttempts(),
                    exception);
        }
    }
}
