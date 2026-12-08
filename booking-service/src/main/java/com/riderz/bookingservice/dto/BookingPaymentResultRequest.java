package com.riderz.bookingservice.dto;

import com.riderz.bookingservice.model.BookingPaymentMethod;
import com.riderz.bookingservice.model.PaymentStatus;

import jakarta.validation.constraints.NotNull;

public record BookingPaymentResultRequest(

        @NotNull
        PaymentStatus paymentStatus,

        @NotNull
        BookingPaymentMethod paymentMethod
) {
}
