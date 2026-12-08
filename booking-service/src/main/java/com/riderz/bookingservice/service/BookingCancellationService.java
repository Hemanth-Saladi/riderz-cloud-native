package com.riderz.bookingservice.service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.bookingservice.client.RideServiceClient;
import com.riderz.bookingservice.dto.BookingActionResponse;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingStatus;

@Service
public class BookingCancellationService {

    private static final Logger log =
            LoggerFactory.getLogger(BookingCancellationService.class);

    private final MongoTemplate mongoTemplate;
    private final RideServiceClient rideServiceClient;

    public BookingCancellationService(
            MongoTemplate mongoTemplate,
            RideServiceClient rideServiceClient) {

        this.mongoTemplate = mongoTemplate;
        this.rideServiceClient = rideServiceClient;
    }

    public BookingActionResponse cancelBooking(
            String bookingId,
            String passengerId) {

        if (bookingId == null || bookingId.isBlank()
                || passengerId == null || passengerId.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking and passenger IDs are required");
        }

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(bookingId),
                        Criteria.where("passengerId").is(passengerId),
                        Criteria.where("status").in(
                                BookingStatus.HELD,
                                BookingStatus.CONFIRMING,
                                BookingStatus.CONFIRMED)
                )
        );

        Update update = new Update()
                .set("status", BookingStatus.CANCELLED)
                .set("cancelledAt", LocalDateTime.now())
                .set("paymentCancellationNotified", false)
                .set("seatReleasePending", true)
                .set("rideCancellationNotificationPublished", false);

        Booking cancelled = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Booking.class);

        if (cancelled == null) {

            Booking existing = mongoTemplate.findOne(
                    new Query(
                            new Criteria().andOperator(
                                    Criteria.where("_id").is(bookingId),
                                    Criteria.where("passengerId").is(passengerId)
                            )
                    ),
                    Booking.class);

            if (existing == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found");
            }

            if (existing.getStatus() == BookingStatus.CANCELLED) {
                return response(existing, "Booking is already cancelled");
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This booking cannot be cancelled in its current state");
        }

        releaseSeats(cancelled);

        Booking latest = mongoTemplate.findById(
                bookingId,
                Booking.class);

        return response(
                latest == null ? cancelled : latest,
                "Booking cancellation accepted. Seat release and payment cancellation are processed independently.");
    }

    private void releaseSeats(Booking booking) {

        try {

            if (booking.getStatus() != BookingStatus.CANCELLED) {
                return;
            }

            if (booking.getHoldId() == null
                    || booking.getSeatIds() == null
                    || booking.getSeatIds().isEmpty()) {

                throw new IllegalStateException(
                        "Booking is missing its seat hold details");
            }

            if (booking.getConfirmedAt() != null) {

                    rideServiceClient.cancelBookedSeats(
                                    booking.getRideId(),
                                    booking.getHoldId(),
                                    booking.getSeatIds());

            } else {

                    try {

                            rideServiceClient.releaseSeats(
                                            booking.getRideId(),
                                            booking.getHoldId(),
                                            booking.getSeatIds());

                    } catch (Exception releaseException) {

                            rideServiceClient.cancelBookedSeats(
                                            booking.getRideId(),
                                            booking.getHoldId(),
                                            booking.getSeatIds());
                    }

            }

            mongoTemplate.updateFirst(
                    new Query(
                            new Criteria().andOperator(
                                    Criteria.where("_id").is(booking.getId()),
                                    Criteria.where("status")
                                            .is(BookingStatus.CANCELLED),
                                    Criteria.where("seatReleasePending")
                                            .is(true)
                            )
                    ),
                    new Update().set("seatReleasePending", false),
                    Booking.class);

            log.info(
                    "Seats released for cancelled booking {}",
                    booking.getId());

        } catch (Exception exception) {

            log.error(
                    "Seat release failed for booking {}. It will be retried.",
                    booking.getId(),
                    exception);
        }
    }

    @Scheduled(fixedDelay = 5000)
    public void retryPendingSeatReleases() {

        List<Booking> pending = mongoTemplate.find(
                new Query(
                        new Criteria().andOperator(
                                Criteria.where("status")
                                        .is(BookingStatus.CANCELLED),
                                Criteria.where("seatReleasePending")
                                        .is(true)
                        )
                ),
                Booking.class);

        for (Booking booking : pending) {
            releaseSeats(booking);
        }
    }

    private BookingActionResponse response(
            Booking booking,
            String message) {

        return new BookingActionResponse(
                booking.getId(),
                booking.getStatus(),
                booking.getPaymentStatus(),
                message,
                booking.getCancelledAt());
    }
}
