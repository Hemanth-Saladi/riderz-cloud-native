package com.riderz.notificationservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record NotificationEvent(
        String eventId,
        String eventType,

        String recipientEmail,
        String recipientName,
        String userId,

        String bookingId,
        String rideId,
        String paymentId,

        String pickupLocation,
        String dropoffLocation,
        LocalDateTime departureTime,

        List<String> seatIds,

        BigDecimal totalFare,
        String currency,

        String paymentMethod,
        String paymentStatus,
        BigDecimal amount,
        String paymentReference,

        LocalDateTime eventCreatedAt
) {
}
