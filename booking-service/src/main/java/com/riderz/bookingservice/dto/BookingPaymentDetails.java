package com.riderz.bookingservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.riderz.bookingservice.model.BookingPaymentMethod;
import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.model.PaymentStatus;

public record BookingPaymentDetails(
        String id,
        String passengerId,
        BigDecimal totalFare,
        String currency,
        BookingStatus status,
        PaymentStatus paymentStatus,
        BookingPaymentMethod paymentMethod,
        LocalDateTime holdExpiresAt,
        String passengerEmail,
        String passengerName
) {
}
