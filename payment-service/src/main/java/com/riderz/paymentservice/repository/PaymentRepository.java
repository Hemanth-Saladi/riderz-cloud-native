package com.riderz.paymentservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.riderz.paymentservice.model.Payment;

public interface PaymentRepository
        extends MongoRepository<Payment, String> {

    List<Payment> findByBookingIdOrderByCreatedAtDesc(
            String bookingId);

    List<Payment> findByPassengerIdOrderByCreatedAtDesc(
            String passengerId);

    Optional<Payment> findByIdempotencyKey(
            String idempotencyKey);

    Optional<Payment> findByIdAndPassengerId(
            String paymentId,
            String passengerId);

    List<Payment> findByBookingNotifiedFalse();

    List<Payment> findByNotificationPublishedFalse();
}
