package com.riderz.bookingservice.controller;

import java.util.List;
import java.util.stream.Collectors;


import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;


import com.riderz.bookingservice.client.UserServiceClient;
import com.riderz.bookingservice.dto.BookingActionResponse;
import com.riderz.bookingservice.dto.BookingPaymentDetails;
import com.riderz.bookingservice.dto.CreateBookingRequest;
import com.riderz.bookingservice.dto.CurrentUserResponse;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.repository.BookingRepository;
import com.riderz.bookingservice.service.BookingCancellationService;
import com.riderz.bookingservice.service.BookingService;
import com.riderz.bookingservice.client.RideServiceClient;
import com.riderz.bookingservice.dto.RideOwnerDetails;
import com.riderz.bookingservice.dto.RiderBookingResponse;
import com.riderz.bookingservice.client.PaymentServiceClient;
import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.model.BookingPaymentMethod;
import com.riderz.bookingservice.model.PaymentStatus;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final BookingCancellationService cancellationService;
    private final BookingRepository bookingRepository;
    private final UserServiceClient userServiceClient;
    private final RideServiceClient rideServiceClient;
    private final PaymentServiceClient paymentServiceClient;

    public BookingController(
            BookingService bookingService,
            BookingCancellationService cancellationService,
            BookingRepository bookingRepository,
            UserServiceClient userServiceClient,
            RideServiceClient rideServiceClient,
            PaymentServiceClient paymentServiceClient) {

        this.bookingService = bookingService;
        this.cancellationService = cancellationService;
        this.bookingRepository = bookingRepository;
        this.userServiceClient = userServiceClient;
        this.rideServiceClient = rideServiceClient;
        this.paymentServiceClient = paymentServiceClient;
    }

    @PostMapping
    public ResponseEntity<Booking> createBooking(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @Valid @RequestBody CreateBookingRequest request) {

        CurrentUserResponse user =
                userServiceClient.getCurrentUser(authorization);

        Booking booking = bookingService.createBooking(
                user.id(),
                user.email(),
                user.username(),
                request);

        return ResponseEntity.status(HttpStatus.CREATED).body(booking);
    }

    @GetMapping("/my-bookings")
    public ResponseEntity<List<Booking>> getMyBookings(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        CurrentUserResponse user =
                userServiceClient.getCurrentUser(authorization);

        return ResponseEntity.ok(
                bookingRepository.findByPassengerId(user.id()));
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<Booking> getBooking(
            @PathVariable String bookingId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        CurrentUserResponse user =
                userServiceClient.getCurrentUser(authorization);

        Booking booking = bookingRepository
                .findByIdAndPassengerId(bookingId, user.id())
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found"));

        return ResponseEntity.ok(booking);
    }

    @GetMapping("/{bookingId}/payment-details")
    public ResponseEntity<BookingPaymentDetails> getPaymentDetails(
            @PathVariable String bookingId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        CurrentUserResponse user =
                userServiceClient.getCurrentUser(authorization);

        Booking booking = bookingRepository
                .findByIdAndPassengerId(bookingId, user.id())
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found"));

        BookingPaymentDetails details = new BookingPaymentDetails(
                booking.getId(),
                booking.getPassengerId(),
                booking.getTotalFare(),
                booking.getCurrency(),
                booking.getStatus(),
                booking.getPaymentStatus(),
                booking.getPaymentMethod(),
                booking.getHoldExpiresAt(),
                booking.getPassengerEmail(),
                booking.getPassengerName());

        return ResponseEntity.ok(details);
    }

    @PostMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingActionResponse> cancelBooking(
            @PathVariable String bookingId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        CurrentUserResponse user =
                userServiceClient.getCurrentUser(authorization);

        return ResponseEntity.ok(
                cancellationService.cancelBooking(
                        bookingId,
                        user.id()));
    }


    @GetMapping("/rider/rides/{rideId}")
    public ResponseEntity<List<RiderBookingResponse>> getRiderBookings(
                    @PathVariable String rideId,
                    @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

            CurrentUserResponse user = userServiceClient.getCurrentUser(authorization);

            RideOwnerDetails ride = rideServiceClient.getRideForOwner(rideId, authorization);

            if (ride == null
                            || !user.id().equals(ride.riderId())) {

                    throw new ResponseStatusException(
                                    HttpStatus.FORBIDDEN,
                                    "You are not authorized to view these passengers");
            }

            List<RiderBookingResponse> bookings = bookingRepository.findByRideId(rideId)
                            .stream()
                            .map(booking -> new RiderBookingResponse(
                                            booking.getId(),
                                            booking.getPassengerName(),
                                            booking.getSeatIds(),
                                            booking.getPickupLocation(),
                                            booking.getTotalFare(),
                                            booking.getCurrency(),
                                            booking.getStatus(),
                                            booking.getPaymentStatus(),
                                            booking.getPaymentMethod(),
                                            booking.getCreatedAt(),
                                            booking.getConfirmedAt()))
                            .collect(Collectors.toList());

            return ResponseEntity.ok(bookings);
    }

    @PostMapping("/rider/rides/{rideId}/bookings/{bookingId}/payment-received")
    public ResponseEntity<String> confirmPaymentReceived(
                    @PathVariable String rideId,
                    @PathVariable String bookingId,
                    @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

            CurrentUserResponse user = userServiceClient.getCurrentUser(authorization);

            RideOwnerDetails ride = rideServiceClient.getRideForOwner(rideId, authorization);

            if (ride == null || !user.id().equals(ride.riderId())) {
                    throw new ResponseStatusException(
                                    HttpStatus.FORBIDDEN,
                                    "Only the ride owner can confirm passenger payments");
            }

            Booking booking = bookingRepository.findById(bookingId)
                            .orElseThrow(() -> new ResponseStatusException(
                                            HttpStatus.NOT_FOUND,
                                            "Booking not found"));

            if (!rideId.equals(booking.getRideId())) {
                    throw new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Booking does not belong to this ride");
            }

            if (booking.getStatus() != BookingStatus.COMPLETED) {
                    throw new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "Payment can only be acknowledged after trip completion");
            }

            if (booking.getPaymentMethod() != BookingPaymentMethod.PAY_TO_RIDER) {
                    throw new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "This booking does not use Pay to Rider");
            }

            if (booking.getPaymentStatus() == PaymentStatus.SUCCESS) {
                    return ResponseEntity.ok("Payment was already acknowledged");
            }

            if (booking.getPaymentStatus() != PaymentStatus.PENDING) {
                    throw new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "This payment cannot be acknowledged");
            }

            paymentServiceClient.confirmPaymentReceived(bookingId);

            return ResponseEntity.ok("Passenger payment receipt acknowledged");
    }

}
