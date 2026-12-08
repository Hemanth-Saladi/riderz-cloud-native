package com.riderz.notificationservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import com.riderz.notificationservice.config.NotificationRabbitMQConfig;
import com.riderz.notificationservice.dto.NotificationEvent;
import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.model.NotificationStatus;

@SpringBootTest(properties = {
        "riderz.notifications.delivery.enabled=false"
})
class NotificationRabbitMQIntegrationTests {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    void shouldDeclareNotificationQueues() {

        QueueInformation notificationQueue =
                rabbitAdmin.getQueueInfo(
                        NotificationRabbitMQConfig.NOTIFICATION_QUEUE);

        QueueInformation deadLetterQueue =
                rabbitAdmin.getQueueInfo(
                        NotificationRabbitMQConfig.NOTIFICATION_DLQ);

        assertNotNull(
                notificationQueue,
                "Notification queue should exist in RabbitMQ");

        assertNotNull(
                deadLetterQueue,
                "Notification dead-letter queue should exist in RabbitMQ");
    }

    @Test
    void shouldReceiveAndPersistNotificationEvent() throws Exception {

        String eventId = UUID.randomUUID().toString();

        String idempotencyKey =
                "user.registered:" + eventId;

        NotificationEvent event = createWelcomeEvent(eventId);

        try {

            rabbitTemplate.convertAndSend(
                    NotificationRabbitMQConfig.NOTIFICATION_EXCHANGE,
                    NotificationRabbitMQConfig.USER_REGISTERED_ROUTING_KEY,
                    event
            );

            Notification notification =
                    waitForNotification(idempotencyKey);

            assertNotNull(
                    notification,
                    "Notification should be persisted after RabbitMQ delivery");

            assertEquals(eventId, notification.getEventId());

            assertEquals(
                    "passenger@example.com",
                    notification.getRecipientEmail());

            assertEquals(
                    NotificationStatus.PENDING,
                    notification.getStatus());

        } finally {
            deleteNotification(idempotencyKey);
        }
    }

    @Test
    void shouldNotCreateDuplicateNotificationForRepeatedEvent()
            throws Exception {

        String eventId = UUID.randomUUID().toString();

        String idempotencyKey =
                "user.registered:" + eventId;

        NotificationEvent event = createWelcomeEvent(eventId);

        try {

            // First delivery.
            rabbitTemplate.convertAndSend(
                    NotificationRabbitMQConfig.NOTIFICATION_EXCHANGE,
                    NotificationRabbitMQConfig.USER_REGISTERED_ROUTING_KEY,
                    event
            );

            Notification firstNotification =
                    waitForNotification(idempotencyKey);

            assertNotNull(firstNotification);

            // Same event delivered again.
            rabbitTemplate.convertAndSend(
                    NotificationRabbitMQConfig.NOTIFICATION_EXCHANGE,
                    NotificationRabbitMQConfig.USER_REGISTERED_ROUTING_KEY,
                    event
            );

            waitForQueueToBecomeIdle();

            Thread.sleep(500);

            long notificationCount = mongoTemplate.count(
                    Query.query(
                            Criteria.where("idempotencyKey")
                                    .is(idempotencyKey)),
                    Notification.class
            );

            assertEquals(
                    1,
                    notificationCount,
                    "Repeated event must not create duplicate notifications");

        } finally {
            deleteNotification(idempotencyKey);
        }
    }

    private NotificationEvent createWelcomeEvent(String eventId) {

        return new NotificationEvent(
                eventId,
                "user.registered",
                "passenger@example.com",
                "Test Passenger",
                "test-user-" + eventId,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                LocalDateTime.now()
        );
    }

    private Notification waitForNotification(
            String idempotencyKey) throws InterruptedException {

        long timeout = System.currentTimeMillis() + 10000;

        while (System.currentTimeMillis() < timeout) {

            Notification notification = mongoTemplate.findOne(
                    Query.query(
                            Criteria.where("idempotencyKey")
                                    .is(idempotencyKey)),
                    Notification.class
            );

            if (notification != null) {
                return notification;
            }

            Thread.sleep(100);
        }

        return null;
    }

    private void waitForQueueToBecomeIdle()
            throws InterruptedException {

        long timeout = System.currentTimeMillis() + 10000;

        while (System.currentTimeMillis() < timeout) {

            QueueInformation queueInfo =
                    rabbitAdmin.getQueueInfo(
                            NotificationRabbitMQConfig.NOTIFICATION_QUEUE);

            if (queueInfo != null && queueInfo.getMessageCount() == 0) {
                return;
            }

            Thread.sleep(100);
        }

        throw new AssertionError(
                "Notification queue did not become idle within 10 seconds");
    }

    private void deleteNotification(String idempotencyKey) {

        mongoTemplate.remove(
                Query.query(
                        Criteria.where("idempotencyKey")
                                .is(idempotencyKey)),
                Notification.class
        );
    }
}
