package com.riderz.notificationservice;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.dto.NotificationEvent;
import com.riderz.notificationservice.messaging.NotificationEventListener;
import com.riderz.notificationservice.service.NotificationEventProcessor;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTests {

    @Mock
    private NotificationEventProcessor eventProcessor;

    private NotificationEventListener eventListener;

    @BeforeEach
    void setUp() {
        eventListener = new NotificationEventListener(eventProcessor);
    }

    @Test
    void shouldPassReceivedEventToProcessor() {

        NotificationEvent event = new NotificationEvent(
                "event-101",
                "user.registered",
                "passenger@example.com",
                "Test Passenger",
                "user-101",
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
                LocalDateTime.now());

        Notification notification = new Notification();
        notification.setId("notification-101");
        notification.setEventId("event-101");

        when(eventProcessor.process(event))
                .thenReturn(notification);

        eventListener.receiveNotificationEvent(event);

        verify(eventProcessor).process(event);
    }

    @Test
    void shouldPropagateProcessingFailure() {

        NotificationEvent event = new NotificationEvent(
                "event-102",
                "user.registered",
                "passenger@example.com",
                "Test Passenger",
                "user-102",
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

        doThrow(new IllegalArgumentException("Invalid event"))
                .when(eventProcessor)
                .process(event);

        assertThrows(
                IllegalArgumentException.class,
                () -> eventListener.receiveNotificationEvent(event)
        );
    }
}
