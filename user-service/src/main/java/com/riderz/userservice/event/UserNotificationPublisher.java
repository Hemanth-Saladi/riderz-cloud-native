package com.riderz.userservice.event;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.riderz.userservice.config.NotificationPublisherConfig;
import com.riderz.userservice.dto.NotificationEvent;
import com.riderz.userservice.model.User;

@Component
public class UserNotificationPublisher {

    private static final String ROUTING_KEY = "user.registered";

    private final RabbitTemplate rabbitTemplate;

    public UserNotificationPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishWelcomeNotification(User user) {

        NotificationEvent event = new NotificationEvent(
                "user:" + user.getId() + ":registered",
                ROUTING_KEY,
                user.getEmail(),
                user.getUsername(),
                user.getId(),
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

        CorrelationData correlationData =
                new CorrelationData(UUID.randomUUID().toString());

        try {

            rabbitTemplate.convertAndSend(
                    NotificationPublisherConfig.NOTIFICATION_EXCHANGE,
                    ROUTING_KEY,
                    event,
                    correlationData
            );

            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(
                            5,
                            TimeUnit.SECONDS
                    );

            if (!confirm.ack()) {
                throw new IllegalStateException(
                        "RabbitMQ rejected welcome notification: "
                                + confirm.reason()
                );
            }

            if (correlationData.getReturned() != null) {
                throw new IllegalStateException(
                        "Welcome notification was returned by RabbitMQ"
                );
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while publishing welcome notification",
                    exception
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not publish welcome notification for user "
                            + user.getId(),
                    exception
            );
        }
    }
}