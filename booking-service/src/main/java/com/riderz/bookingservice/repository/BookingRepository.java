package com.riderz.bookingservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingStatus;

public interface BookingRepository extends MongoRepository<Booking, String> {

    List<Booking> findByPassengerId(String passengerId);

    List<Booking> findByRideId(String rideId);

    Optional<Booking> findByHoldId(String holdId);

    List<Booking> findByPassengerIdAndStatus(
            String passengerId,
            BookingStatus status);

    Optional<Booking> findByIdAndPassengerId(
            String id,
            String passengerId);

    List<Booking> findByStatusAndPaymentCancellationNotifiedFalse(
        BookingStatus status);

    List<Booking> findByStatusAndConfirmationNotificationPublishedFalseAndPassengerEmailIsNotNull(
        BookingStatus status);

    List<Booking> findByStatusAndRideCancellationNotificationPublishedFalseAndPassengerEmailIsNotNull(
        BookingStatus status);
}
