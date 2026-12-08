package com.riderz.bookingservice.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.bookingservice.client.RideServiceClient;
import com.riderz.bookingservice.dto.CreateBookingRequest;
import com.riderz.bookingservice.dto.RideSeatResponse;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.model.PaymentStatus;
import com.riderz.bookingservice.repository.BookingRepository;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final RideServiceClient rideServiceClient;
    private final RideCancellationService rideCancellationService;

    public BookingService(
            BookingRepository bookingRepository,
            RideServiceClient rideServiceClient,
            RideCancellationService rideCancellationService) {

        this.bookingRepository = bookingRepository;
        this.rideServiceClient = rideServiceClient;
        this.rideCancellationService = rideCancellationService;
    }

    public Booking createBooking(
            String passengerId,
            String passengerEmail,
            String passengerName,
            CreateBookingRequest request) {

        if (passengerId == null || passengerId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Passenger ID is required");
        }

        if (request == null
                || request.rideId() == null
                || request.rideId().isBlank()
                || request.seatIds() == null
                || request.seatIds().isEmpty()
                || request.pickupLocation() == null
                || request.pickupLocation().isBlank()
                || request.pickupLocation().length() > 500) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ride ID, seats and a valid pickup location are required");
        }

        if (new HashSet<>(request.seatIds()).size()
                != request.seatIds().size()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate seat IDs are not allowed");
        }

        for (String seatId : request.seatIds()) {
            if (seatId == null || !seatId.matches("P[1-6]")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid passenger seat ID: " + seatId);
            }
        }

        // Step 1: Reject booking attempts for already-cancelled rides.
        if (rideCancellationService.isRideCancelled(request.rideId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This ride has been cancelled");
        }

        String holdId = UUID.randomUUID().toString();

        // Step 2: Atomically reserve seats in Ride Service.
        Map<String, RideSeatResponse> heldSeats =
                rideServiceClient.holdSeats(
                        request.rideId(),
                        holdId,
                        request.seatIds());

        // Step 3: Validate held seats and calculate the fare.
        BigDecimal totalFare = BigDecimal.ZERO;
        LocalDateTime holdExpiresAt = null;

        for (String seatId : request.seatIds()) {

            RideSeatResponse seat = heldSeats.get(seatId);

            if (seat == null
                    || !"HELD".equals(seat.status())
                    || !holdId.equals(seat.holdId())
                    || seat.price() == null
                    || seat.holdExpiresAt() == null
                    || !seat.holdExpiresAt().isAfter(LocalDateTime.now())) {

                releaseSeatsSafely(
                        request.rideId(),
                        holdId,
                        request.seatIds());

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Ride Service returned invalid held-seat details");
            }

            totalFare = totalFare.add(seat.price());

            if (holdExpiresAt == null
                    || seat.holdExpiresAt().isBefore(holdExpiresAt)) {
                holdExpiresAt = seat.holdExpiresAt();
            }
        }

        // Step 4: Check again in case cancellation happened during the hold.
        if (rideCancellationService.isRideCancelled(request.rideId())) {

            releaseSeatsSafely(
                    request.rideId(),
                    holdId,
                    request.seatIds());

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This ride was cancelled while booking was in progress");
        }

        // Step 5: Create the booking document.
        Booking booking = new Booking();

        booking.setPassengerId(passengerId);
        booking.setPassengerEmail(passengerEmail);
        booking.setPassengerName(passengerName);
        booking.setConfirmationNotificationPublished(false);
        booking.setRideCancellationNotificationPublished(false);
        booking.setRideId(request.rideId());
        booking.setSeatIds(request.seatIds());
        booking.setPickupLocation(request.pickupLocation().trim());
        booking.setSeatReleasePending(false);
        booking.setHoldId(holdId);
        booking.setTotalFare(totalFare);
        booking.setCurrency("INR");
        booking.setStatus(BookingStatus.HELD);
        booking.setPaymentStatus(PaymentStatus.PENDING);
        booking.setCreatedAt(LocalDateTime.now());
        booking.setHoldExpiresAt(holdExpiresAt);

        // Step 6: Persist booking.
        try {

            Booking savedBooking = bookingRepository.save(booking);

            // Step 7: Final race-condition check.
            // If cancellation was processed before this booking was saved,
            // the persistent cancellation marker catches it here.
            if (rideCancellationService.cancelIfRideCancelled(savedBooking)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This ride was cancelled while booking was being created");
            }

            return savedBooking;

        } catch (RuntimeException exception) {

            // Compensating action if persistence fails.
            // Do not release here for the cancellation case:
            // cancelIfRideCancelled already attempts that release.
            if (!(exception instanceof ResponseStatusException)) {
                releaseSeatsSafely(
                        request.rideId(),
                        holdId,
                        request.seatIds());
            }

            throw exception;
        }
    }

    private void releaseSeatsSafely(
            String rideId,
            String holdId,
            List<String> seatIds) {

        try {
            rideServiceClient.releaseSeats(
                    rideId,
                    holdId,
                    seatIds);

        } catch (RuntimeException releaseException) {

            // Ride Service expiry cleanup is the fallback.
            System.err.println(
                    "WARNING: Could not release seat hold "
                            + holdId
                            + ". Ride Service expiry cleanup must recover it.");
        }
    }
}
