package com.riderz.paymentservice.dto;

public record BookingCancelledEvent(
        String eventType,
        String bookingId) {
}
