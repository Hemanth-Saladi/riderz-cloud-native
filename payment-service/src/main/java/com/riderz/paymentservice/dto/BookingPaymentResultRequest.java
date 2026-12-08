package com.riderz.paymentservice.dto;

import com.riderz.paymentservice.model.PaymentMethod;
import com.riderz.paymentservice.model.PaymentStatus;

public record BookingPaymentResultRequest(
        PaymentStatus paymentStatus,
        PaymentMethod paymentMethod
) {
}
