package com.riderz.bookingservice.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.riderz.bookingservice.dto.BookingPaymentResultRequest;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.service.BookingPaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/internal/bookings")
public class InternalBookingPaymentController {

    private final BookingPaymentService bookingPaymentService;
    private final String internalPaymentSecret;

    public InternalBookingPaymentController(
            BookingPaymentService bookingPaymentService,
            @Value("${riderz.internal.payment-secret}")
            String internalPaymentSecret) {

        this.bookingPaymentService = bookingPaymentService;
        this.internalPaymentSecret = internalPaymentSecret;
    }

    @PostMapping("/{bookingId}/payment-result")
    public ResponseEntity<Booking> receivePaymentResult(
            @PathVariable String bookingId,
            @RequestHeader("X-Internal-Service-Key") String suppliedSecret,
            @Valid @RequestBody BookingPaymentResultRequest request) {

        if (!MessageDigest.isEqual(
                internalPaymentSecret.getBytes(StandardCharsets.UTF_8),
                suppliedSecret.getBytes(StandardCharsets.UTF_8))) {

            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid internal service credentials");
        }

        return ResponseEntity.ok(
                bookingPaymentService.applyPaymentResult(bookingId, request));
    }
}
