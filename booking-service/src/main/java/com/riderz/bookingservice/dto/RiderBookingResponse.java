package com.riderz.bookingservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.riderz.bookingservice.model.BookingPaymentMethod;
import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.model.PaymentStatus;

public record RiderBookingResponse(
        String bookingId,
        String passengerName,
        List<String> seatIds,
        String pickupLocation,
        BigDecimal totalFare,
        String currency,
        BookingStatus status,
        PaymentStatus paymentStatus,
        BookingPaymentMethod paymentMethod,
        LocalDateTime createdAt,
        LocalDateTime confirmedAt
) {
}
