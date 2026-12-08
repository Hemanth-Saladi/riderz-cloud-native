package com.riderz.notificationservice.service;

import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.model.NotificationStatus;
import com.riderz.notificationservice.model.NotificationType;
import com.riderz.notificationservice.repository.NotificationRepository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(
            NotificationRepository notificationRepository) {

        this.notificationRepository = notificationRepository;
    }

    // Backward-compatible method.
    // Existing callers can continue using this signature.
    public Notification createNotification(
            String idempotencyKey,
            String eventId,
            String recipientEmail,
            String recipientName,
            NotificationType type,
            String subject,
            String message) {

        return createNotification(
                idempotencyKey,
                eventId,
                null,
                recipientEmail,
                recipientName,
                type,
                subject,
                message
        );
    }


    // New method with userId.
    public Notification createNotification(
            String idempotencyKey,
            String eventId,
            String userId,
            String recipientEmail,
            String recipientName,
            NotificationType type,
            String subject,
            String message) {

        validateNotification(
                idempotencyKey,
                recipientEmail,
                type,
                subject,
                message
        );

        Optional<Notification> existing =
                notificationRepository.findByIdempotencyKey(idempotencyKey);

        if (existing.isPresent()) {
            return existing.get();
        }

        Notification notification = new Notification();

        notification.setIdempotencyKey(idempotencyKey);
        notification.setEventId(eventId);
        notification.setUserId(userId);

        notification.setRecipientEmail(recipientEmail);
        notification.setRecipientName(recipientName);
        notification.setType(type);
        notification.setSubject(subject);
        notification.setMessage(message);

        notification.setStatus(NotificationStatus.PENDING);
        notification.setAttempts(0);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setNextAttemptAt(LocalDateTime.now());

        notification.setRead(false);

        try {
            return notificationRepository.save(notification);
        } catch (DuplicateKeyException exception) {
            return notificationRepository
                    .findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> exception);
        }
    }

    
    private void validateNotification(
            String idempotencyKey,
            String recipientEmail,
            NotificationType type,
            String subject,
            String message) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Idempotency key is required."
            );
        }

        if (recipientEmail == null || recipientEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Recipient email is required."
            );
        }

        if (type == null) {
            throw new IllegalArgumentException(
                    "Notification type is required."
            );
        }

        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException(
                    "Email subject is required."
            );
        }

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Email message is required."
            );
        }
    }
}