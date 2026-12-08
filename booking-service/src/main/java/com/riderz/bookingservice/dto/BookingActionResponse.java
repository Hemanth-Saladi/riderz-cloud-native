package com.riderz.bookingservice.dto;

import java.time.LocalDateTime;

import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.model.PaymentStatus;

public record BookingActionResponse(
        String bookingId,
        BookingStatus status,
        PaymentStatus paymentStatus,
        String message,
        LocalDateTime updatedAt
) {}