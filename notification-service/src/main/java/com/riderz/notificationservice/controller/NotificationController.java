package com.riderz.notificationservice.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.repository.NotificationRepository;
import com.riderz.notificationservice.service.NotificationIdentityClient;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository repository;
    private final NotificationIdentityClient identityClient;

    public NotificationController(
            NotificationRepository repository,
            NotificationIdentityClient identityClient) {
        this.repository = repository;
        this.identityClient = identityClient;
    }

    @GetMapping
    public NotificationList getNotifications(
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization) {

        String userId =
                identityClient.getAuthenticatedUserId(authorization);

        List<Notification> all =
                repository.findByUserIdOrderByCreatedAtDesc(userId);

        List<NotificationItem> items = all.stream()
                .limit(50)
                .map(this::toItem)
                .toList();

        long unreadCount =
                repository.countByUserIdAndReadFalse(userId);

        return new NotificationList(items, unreadCount);
    }

    @PatchMapping("/{id}/read")
    public NotificationItem markAsRead(
            @PathVariable String id,
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization) {

        String userId =
                identityClient.getAuthenticatedUserId(authorization);

        Notification notification =
                repository.findByIdAndUserId(id, userId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Notification not found"
                                ));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notification = repository.save(notification);
        }

        return toItem(notification);
    }

    @PatchMapping("/read-all")
    public ReadAllResponse markAllAsRead(
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization) {

        String userId =
                identityClient.getAuthenticatedUserId(authorization);

        List<Notification> unread =
                repository.findByUserIdAndReadFalseOrderByCreatedAtDesc(
                        userId
                );

        LocalDateTime now = LocalDateTime.now();

        unread.forEach(notification -> {
            notification.setRead(true);
            notification.setReadAt(now);
        });

        repository.saveAll(unread);

        return new ReadAllResponse(unread.size());
    }

    private NotificationItem toItem(Notification notification) {
        return new NotificationItem(
                notification.getId(),
                notification.getType().name(),
                notification.getSubject(),
                notification.getMessage(),
                notification.getCreatedAt(),
                notification.isRead()
        );
    }

    public record NotificationItem(
            String id,
            String type,
            String subject,
            String message,
            LocalDateTime createdAt,
            boolean read
    ) {}

    public record NotificationList(
            List<NotificationItem> notifications,
            long unreadCount
    ) {}

    public record ReadAllResponse(int updatedCount) {}
}
