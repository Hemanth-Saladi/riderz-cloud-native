package com.riderz.paymentservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingPaymentDetails(
        String id,
        String passengerId,
        BigDecimal totalFare,
        String currency,
        String status,
        String paymentStatus,
        String paymentMethod,
        LocalDateTime holdExpiresAt,
        String passengerEmail,
        String passengerName
) {
}
