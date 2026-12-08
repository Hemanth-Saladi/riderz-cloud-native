package com.riderz.notificationservice;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.riderz.notificationservice.dto.NotificationEvent;
import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.model.NotificationType;
import com.riderz.notificationservice.service.NotificationEventProcessor;
import com.riderz.notificationservice.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class NotificationEventProcessorTests {

    @Mock
    private NotificationService notificationService;

    private NotificationEventProcessor eventProcessor;

    private Notification notification;

    @BeforeEach
    void setUp() {
        eventProcessor =
                new NotificationEventProcessor(notificationService);

        notification = new Notification();
    }

    @Test
    void shouldProcessUserRegisteredEvent() {

        NotificationEvent event = event(
                "event-001",
                "user.registered"
        );

        when(notificationService.createNotification(
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        any(NotificationType.class),
                        anyString(),
                        anyString())).thenReturn(notification);

        eventProcessor.process(event);

        verify(notificationService).createNotification(
                eq("user.registered:event-001"),
                eq("event-001"),
                eq("user-001"),
                eq("passenger@example.com"),
                eq("Test Passenger"),
                eq(NotificationType.WELCOME),
                eq("Welcome to Riderz!"),
                any()
        );
    }

    @Test
    void shouldProcessBookingConfirmedEvent() {

        NotificationEvent event = new NotificationEvent(
                "event-002",
                "booking.confirmed",
                "passenger@example.com",
                "Test Passenger",
                "user-001",
                "booking-001",
                "ride-001",
                null,
                "Nellore",
                "Chennai",
                LocalDateTime.now().plusDays(1),
                List.of("P1", "P2"),
                new BigDecimal("375"),
                "INR",
                null,
                null,
                null,
                null,
                LocalDateTime.now()
        );

        when(notificationService.createNotification(
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        any(NotificationType.class),
                        anyString(),
                        anyString())).thenReturn(notification);

        eventProcessor.process(event);

        verify(notificationService).createNotification(
                eq("booking.confirmed:event-002"),
                eq("event-002"),
                eq("user-001"),
                eq("passenger@example.com"),
                eq("Test Passenger"),
                eq(NotificationType.BOOKING_CONFIRMED),
                eq("Your Riderz booking is confirmed"),
                any()
        );
    }

    @Test
    void shouldProcessRideCancelledEvent() {

        NotificationEvent event = new NotificationEvent(
                "event-003",
                "ride.cancelled",
                "passenger@example.com",
                "Test Passenger",
                "user-001",
                "booking-001",
                "ride-001",
                null,
                "Nellore",
                "Chennai",
                LocalDateTime.now().plusDays(1),
                null,
                null,
                "INR",
                null,
                null,
                null,
                null,
                LocalDateTime.now()
        );

        when(notificationService.createNotification(
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        any(NotificationType.class),
                        anyString(),
                        anyString())).thenReturn(notification);

        eventProcessor.process(event);

        verify(notificationService).createNotification(
                eq("ride.cancelled:event-003"),
                eq("event-003"),
                eq("user-001"),
                eq("passenger@example.com"),
                eq("Test Passenger"),
                eq(NotificationType.RIDE_CANCELLED),
                eq("Your Riderz ride has been cancelled"),
                any()
        );
    }

    @Test
    void shouldMapPendingPaymentEventCorrectly() {

        NotificationEvent event = new NotificationEvent(
                "event-004",
                "payment.updated",
                "passenger@example.com",
                "Test Passenger",
                "user-001",
                "booking-001",
                "ride-001",
                "payment-001",
                null,
                null,
                null,
                null,
                new BigDecimal("375"),
                "INR",
                "PAY_TO_RIDER",
                "PENDING",
                new BigDecimal("375"),
                "RZP-REFERENCE",
                LocalDateTime.now()
        );

        when(notificationService.createNotification(
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        any(NotificationType.class),
                        anyString(),
                        anyString())).thenReturn(notification);

        eventProcessor.process(event);

        verify(notificationService).createNotification(
                eq("payment.updated:event-004"),
                eq("event-004"),
                eq("user-001"),
                eq("passenger@example.com"),
                eq("Test Passenger"),
                eq(NotificationType.PAYMENT_PENDING),
                eq("Riderz fare recorded - payment pending"),
                any()
        );
    }

    @Test
    void shouldMapCancelledPaymentEventCorrectly() {

        NotificationEvent event = new NotificationEvent(
                "event-005",
                "payment.updated",
                "passenger@example.com",
                "Test Passenger",
                "user-001",
                "booking-001",
                "ride-001",
                "payment-001",
                null,
                null,
                null,
                null,
                new BigDecimal("375"),
                "INR",
                "PAY_TO_RIDER",
                "CANCELLED",
                new BigDecimal("375"),
                "RZP-REFERENCE",
                LocalDateTime.now()
        );

        when(notificationService.createNotification(
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString(),
                        any(NotificationType.class),
                        anyString(),
                        anyString())).thenReturn(notification);

        eventProcessor.process(event);

        verify(notificationService).createNotification(
                eq("payment.updated:event-005"),
                eq("event-005"),
                eq("user-001"),
                eq("passenger@example.com"),
                eq("Test Passenger"),
                eq(NotificationType.PAYMENT_CANCELLED),
                eq("Riderz payment obligation cancelled"),
                any()
        );
    }

    @Test
    void shouldRejectEventWithoutEventId() {

        NotificationEvent event = new NotificationEvent(
                null,
                "user.registered",
                "passenger@example.com",
                "Test Passenger",
                "user-001",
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

        assertThrows(
                IllegalArgumentException.class,
                () -> eventProcessor.process(event)
        );
    }

    @Test
    void shouldRejectUnsupportedEventType() {

        NotificationEvent event = event(
                "event-006",
                "unknown.event"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> eventProcessor.process(event)
        );
    }

    private NotificationEvent event(
            String eventId,
            String eventType) {

        return new NotificationEvent(
                eventId,
                eventType,
                "passenger@example.com",
                "Test Passenger",
                "user-001",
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
}
