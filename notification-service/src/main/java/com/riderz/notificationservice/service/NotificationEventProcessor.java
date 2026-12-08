package com.riderz.notificationservice.service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.riderz.notificationservice.dto.NotificationEvent;
import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.model.NotificationType;

@Service
public class NotificationEventProcessor {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final NotificationService notificationService;

    public NotificationEventProcessor(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    public Notification process(NotificationEvent event) {

        validateEvent(event);

        String eventType = event.eventType().trim().toLowerCase(Locale.ROOT);

        NotificationType type;
        String subject;
        String message;

        switch (eventType) {

            case "user.registered" -> {
                type = NotificationType.WELCOME;
                subject = "Welcome to Riderz!";
                message = buildWelcomeMessage(event);
            }

            case "booking.confirmed" -> {
                type = NotificationType.BOOKING_CONFIRMED;
                subject = "Your Riderz booking is confirmed";
                message = buildBookingConfirmedMessage(event);
            }

            case "booking.cancelled" -> {
                type = NotificationType.BOOKING_CANCELLED;
                subject = "Your Riderz booking has been cancelled";
                message = buildBookingCancelledMessage(event);
            }

            case "ride.cancelled" -> {
                type = NotificationType.RIDE_CANCELLED;
                subject = "Your Riderz ride has been cancelled";
                message = buildRideCancelledMessage(event);
            }

            case "ride.started" -> {
                type = NotificationType.RIDE_STARTED;
                subject = "Your Riderz ride has started";
                message = buildRideLifecycleMessage(event, true);
            }

            case "ride.completed" -> {
                type = NotificationType.RIDE_COMPLETED;
                subject = "Your Riderz ride is complete";
                message = buildRideLifecycleMessage(event, false);
            }

            case "payment.updated" -> {
                type = resolvePaymentNotificationType(event);
                subject = buildPaymentSubject(event);
                message = buildPaymentMessage(event);
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported notification event type: " + event.eventType()
            );
        }

        String idempotencyKey =
                event.eventType().trim().toLowerCase(Locale.ROOT)
                        + ":" + event.eventId().trim();

        return notificationService.createNotification(
                idempotencyKey,
                event.eventId(),
                event.userId(),
                event.recipientEmail(),
                event.recipientName(),
                type,
                subject,
                message
        );
    }

    private void validateEvent(NotificationEvent event) {

        if (event == null) {
            throw new IllegalArgumentException(
                    "Notification event cannot be null."
            );
        }

        requireValue(event.eventId(), "Event ID");
        requireValue(event.eventType(), "Event type");
        requireValue(event.recipientEmail(), "Recipient email");

        String eventType =
                event.eventType().trim().toLowerCase(Locale.ROOT);

        switch (eventType) {

            case "user.registered" -> {
                // Recipient details are sufficient.
            }

            case "booking.confirmed" -> {
                requireValue(event.bookingId(), "Booking ID");
                requireValue(event.rideId(), "Ride ID");
            }

            case "booking.cancelled" -> {
                requireValue(event.bookingId(), "Booking ID");
            }

            case "ride.cancelled", "ride.started", "ride.completed" -> {
                requireValue(event.bookingId(), "Booking ID");
                requireValue(event.rideId(), "Ride ID");
            }

            case "payment.updated" -> {
                requireValue(event.bookingId(), "Booking ID");
                requireValue(event.paymentId(), "Payment ID");
                requireValue(event.paymentStatus(), "Payment status");
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported notification event type: " + event.eventType()
            );
        }
    }

    private void requireValue(String value, String fieldName) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required in the notification event."
            );
        }
    }

    private String greeting(NotificationEvent event) {

        if (event.recipientName() == null
                || event.recipientName().isBlank()) {
            return "Hello,";
        }

        return "Hello " + event.recipientName().trim() + ",";
    }

    private String buildWelcomeMessage(NotificationEvent event) {

        return greeting(event) + "\n\n"
                + "Welcome to Riderz!\n\n"
                + "We're glad to have you with us. "
                + "You can now discover rides, publish your own rides, "
                + "and manage your travel bookings through Riderz.\n\n"
                + "Thank you for joining our community.\n\n"
                + "Safe travels,\n"
                + "Team Riderz";
    }

    private String buildBookingConfirmedMessage(
            NotificationEvent event) {

        StringBuilder message = new StringBuilder();

        message.append(greeting(event))
                .append("\n\n")
                .append("Your booking has been confirmed.\n\n")
                .append("Booking ID: ").append(event.bookingId())
                .append("\nRide ID: ").append(event.rideId());

        appendRoute(message, event);
        appendSeats(message, event);

        if (event.totalFare() != null) {
            message.append("\nTotal fare: ")
                    .append(formatMoney(event.totalFare(), event.currency()));
        }

        if (event.departureTime() != null) {
            message.append("\nDeparture: ")
                    .append(DATE_FORMAT.format(event.departureTime()));
        }

        message.append("\n\nThank you for choosing Riderz.")
                .append("\n\nSafe travels,\nTeam Riderz");

        return message.toString();
    }

    private String buildBookingCancelledMessage(
            NotificationEvent event) {

        return greeting(event) + "\n\n"
                + "Your booking has been cancelled.\n\n"
                + "Booking ID: " + event.bookingId() + "\n"
                + "If you believe this cancellation is incorrect, "
                + "please contact Riderz support.\n\n"
                + "Team Riderz";
    }

    private String buildRideCancelledMessage(
            NotificationEvent event) {

        StringBuilder message = new StringBuilder();

        message.append(greeting(event))
                .append("\n\n")
                .append("We're sorry, but the ride associated with your booking "
                        + "has been cancelled by the driver.\n\n")
                .append("Booking ID: ").append(event.bookingId())
                .append("\nRide ID: ").append(event.rideId());

        appendRoute(message, event);

        if (event.departureTime() != null) {
            message.append("\nScheduled departure: ")
                    .append(DATE_FORMAT.format(event.departureTime()));
        }

        message.append("\n\nYour booking is now cancelled. "
                + "Please search for another available ride.\n\n")
                .append("Team Riderz");

        return message.toString();
    }

    private String buildRideLifecycleMessage(
            NotificationEvent event,
            boolean started) {

        StringBuilder message = new StringBuilder();

        message.append(greeting(event))
                .append("\n\n")
                .append(started
                        ? "Your Riderz ride has now started."
                        : "Your Riderz ride has been marked as completed.")
                .append("\n\n")
                .append("Booking ID: ").append(event.bookingId())
                .append("\nRide ID: ").append(event.rideId());

        appendSeats(message, event);

        message.append(started
                ? "\n\nHave a safe journey!\nTeam Riderz"
                : "\n\nThank you for travelling with Riderz.\nTeam Riderz");

        return message.toString();
    }

    private NotificationType resolvePaymentNotificationType(
            NotificationEvent event) {

        String status = event.paymentStatus()
                .trim()
                .toUpperCase(Locale.ROOT);

        return switch (status) {
            case "PENDING" -> NotificationType.PAYMENT_PENDING;
            case "CANCELLED" -> NotificationType.PAYMENT_CANCELLED;
            case "FAILED" -> NotificationType.PAYMENT_FAILED;
            default -> NotificationType.PAYMENT_UPDATED;
        };
    }

    private String buildPaymentSubject(NotificationEvent event) {

        String status = event.paymentStatus()
                .trim()
                .toUpperCase(Locale.ROOT);

        return switch (status) {
            case "PENDING" -> "Riderz fare recorded - payment pending";
            case "CANCELLED" -> "Riderz payment obligation cancelled";
            case "FAILED" -> "Riderz payment attempt failed";
            default -> "Riderz payment status updated";
        };
    }

    private String buildPaymentMessage(NotificationEvent event) {

        String status = event.paymentStatus()
                .trim()
                .toUpperCase(Locale.ROOT);

        StringBuilder message = new StringBuilder();

        message.append(greeting(event))
                .append("\n\n");

        switch (status) {

            case "PENDING" -> message.append(
                    "Your Pay to Driver fare has been recorded as pending. "
                    + "No money has been collected or transferred by Riderz. "
                    + "Please pay the driver directly as agreed."
            );

            case "CANCELLED" -> message.append(
                    "The outstanding Pay to Driver payment obligation "
                    + "for this cancelled booking has also been cancelled. "
                    + "No refund or money transfer was made by Riderz."
            );

            case "FAILED" -> message.append(
                    "Your payment attempt was unsuccessful. "
                    + "Please review your booking and payment details."
            );

            default -> message.append(
                    "Your payment status has been updated to "
                    + status + "."
            );
        }

        message.append("\n\nBooking ID: ").append(event.bookingId())
                .append("\nPayment ID: ").append(event.paymentId());

        if (event.amount() != null) {
            message.append("\nAmount: ")
                    .append(formatMoney(event.amount(), event.currency()));
        }

        if (event.paymentMethod() != null) {
            message.append("\nPayment method: ")
                    .append(event.paymentMethod());
        }

        if (event.paymentReference() != null) {
            message.append("\nPayment reference: ")
                    .append(event.paymentReference());
        }

        message.append("\n\nTeam Riderz");

        return message.toString();
    }

    private void appendRoute(
            StringBuilder message,
            NotificationEvent event) {

        if (event.pickupLocation() != null
                && !event.pickupLocation().isBlank()) {
            message.append("\nFrom: ").append(event.pickupLocation());
        }

        if (event.dropoffLocation() != null
                && !event.dropoffLocation().isBlank()) {
            message.append("\nTo: ").append(event.dropoffLocation());
        }
    }

    private void appendSeats(
            StringBuilder message,
            NotificationEvent event) {

        List<String> seatIds = event.seatIds();

        if (seatIds != null && !seatIds.isEmpty()) {
            message.append("\nSeats: ")
                    .append(String.join(", ", seatIds));
        }
    }

    private String formatMoney(BigDecimal amount, String currency) {

        String currencyCode =
                currency == null || currency.isBlank()
                        ? "INR"
                        : currency.trim().toUpperCase(Locale.ROOT);

        return currencyCode + " " + amount.toPlainString();
    }
}
