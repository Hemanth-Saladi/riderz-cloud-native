package com.riderz.notificationservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.riderz.notificationservice.model.Notification;

public interface NotificationRepository
        extends MongoRepository<Notification, String> {

    Optional<Notification> findByIdempotencyKey(String idempotencyKey);

    List<Notification> findByRecipientEmailOrderByCreatedAtDesc(
            String recipientEmail
    );

    List<Notification> findByUserIdOrderByCreatedAtDesc(
                    String userId);

    List<Notification> findByUserIdAndReadFalseOrderByCreatedAtDesc(
                    String userId);

    long countByUserIdAndReadFalse(String userId);

    Optional<Notification> findByIdAndUserId(
                    String id,
                    String userId);
}
