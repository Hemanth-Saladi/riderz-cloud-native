package com.riderz.bookingservice.event;

public record BookingCancelledEvent(
        String eventType,
        String bookingId) {
}
