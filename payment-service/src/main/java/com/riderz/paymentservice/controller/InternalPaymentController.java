package com.riderz.paymentservice.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.riderz.paymentservice.dto.PaymentResponse;
import com.riderz.paymentservice.service.PaymentService;

@RestController
@RequestMapping("/internal/payments")
public class InternalPaymentController {

    private final PaymentService paymentService;
    private final String internalSecret;

    public InternalPaymentController(
            PaymentService paymentService,
            @Value("${riderz.internal.payment-secret}") String internalSecret) {

        this.paymentService = paymentService;
        this.internalSecret = internalSecret;
    }

    @PostMapping("/bookings/{bookingId}/received")
    public ResponseEntity<PaymentResponse> confirmPaymentReceived(
            @PathVariable String bookingId,
            @RequestHeader("X-Internal-Service-Key") String suppliedSecret) {

        if (!MessageDigest.isEqual(
                internalSecret.getBytes(StandardCharsets.UTF_8),
                suppliedSecret.getBytes(StandardCharsets.UTF_8))) {

            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid internal service credentials");
        }

        return ResponseEntity.ok(
                paymentService.confirmPayToRiderReceived(bookingId));
    }
}