package com.riderz.notificationservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.riderz.notificationservice.config.NotificationRabbitMQConfig;
import com.riderz.notificationservice.dto.NotificationEvent;
import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.service.NotificationEventProcessor;

@Component
public class NotificationEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationEventListener.class);

    private final NotificationEventProcessor eventProcessor;

    public NotificationEventListener(
            NotificationEventProcessor eventProcessor) {

        this.eventProcessor = eventProcessor;
    }

    @RabbitListener(
            queues = NotificationRabbitMQConfig.NOTIFICATION_QUEUE
    )
    public void receiveNotificationEvent(NotificationEvent event) {

        log.info(
                "Received notification event. Type: {}, Event ID: {}",
                event == null ? null : event.eventType(),
                event == null ? null : event.eventId()
        );

        Notification notification = eventProcessor.process(event);

        log.info(
                "Notification event persisted. Notification ID: {}, "
                        + "Event ID: {}, Status: {}",
                notification.getId(),
                notification.getEventId(),
                notification.getStatus()
        );
    }
}
