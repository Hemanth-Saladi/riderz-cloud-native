package com.riderz.paymentservice.dto;

import com.riderz.paymentservice.model.PaymentMethod;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PaymentRequest(

        @NotBlank
        String bookingId,

        @NotNull
        PaymentMethod paymentMethod,

        @NotBlank
        String idempotencyKey
) {
}
