package com.riderz.paymentservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.riderz.paymentservice.model.PaymentMethod;
import com.riderz.paymentservice.model.PaymentStatus;

public record PaymentResponse(
        String paymentId,
        String bookingId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        PaymentStatus status,
        String paymentReference,
        LocalDateTime createdAt,
        LocalDateTime processedAt
) {
}
