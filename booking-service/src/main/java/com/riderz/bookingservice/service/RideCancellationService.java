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
import org.springframework.stereotype.Service;

import com.riderz.bookingservice.client.RideServiceClient;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.model.CancelledRide;
import com.riderz.bookingservice.repository.BookingRepository;

import org.springframework.scheduling.annotation.Scheduled;

import com.riderz.bookingservice.event.BookingCancellationEventPublisher;

@Service
public class RideCancellationService {

    private static final Logger log =
            LoggerFactory.getLogger(RideCancellationService.class);

    private final MongoTemplate mongoTemplate;
    private final BookingRepository bookingRepository;
    private final RideServiceClient rideServiceClient;
    private final BookingCancellationEventPublisher eventPublisher;

    public RideCancellationService(
            MongoTemplate mongoTemplate,
            BookingRepository bookingRepository,
            RideServiceClient rideServiceClient,
            BookingCancellationEventPublisher eventPublisher) {

        this.mongoTemplate = mongoTemplate;
        this.bookingRepository = bookingRepository;
        this.rideServiceClient = rideServiceClient;
        this.eventPublisher = eventPublisher;
    }

    public void processCancellation(String rideId) {

        if (rideId == null || rideId.isBlank()) {
            throw new IllegalArgumentException(
                    "Ride ID is required");
        }

        // Persist the cancellation marker first.
        // Repeated events do not overwrite the original timestamp.
        Query markerQuery = new Query(
                Criteria.where("_id").is(rideId));

        Update markerUpdate = new Update()
                .setOnInsert("cancelledAt", LocalDateTime.now());

        mongoTemplate.upsert(
                markerQuery,
                markerUpdate,
                CancelledRide.class);

        log.info(
                "Cancellation marker recorded for ride {}",
                rideId);

        // Process every booking associated with this ride.
        List<Booking> bookings =
                bookingRepository.findByRideId(rideId);

        int cancelledCount = 0;

        for (Booking booking : bookings) {

            if (cancelBooking(booking)) {
                cancelledCount++;
            }
        }

        log.info(
                "Ride cancellation processed for ride {}. "
                        + "Newly cancelled bookings: {}",
                rideId,
                cancelledCount);
    }

    public boolean isRideCancelled(String rideId) {

        return rideId != null
                && mongoTemplate.exists(
                        new Query(
                                Criteria.where("_id").is(rideId)),
                        CancelledRide.class);
    }

    public boolean cancelIfRideCancelled(Booking booking) {

        if (booking == null || booking.getRideId() == null) {
            return false;
        }

        if (!isRideCancelled(booking.getRideId())) {
            return false;
        }

        cancelBooking(booking);

        return true;
    }

    
    
    private boolean cancelBooking(Booking booking) {

            LocalDateTime now = LocalDateTime.now();

            Query query = new Query(
                            new Criteria().andOperator(
                                            Criteria.where("_id").is(booking.getId()),
                                            Criteria.where("status").in(
                                                            BookingStatus.HELD,
                                                            BookingStatus.CONFIRMING,
                                                            BookingStatus.CONFIRMED)));

            Update update = new Update()
                            .set("status", BookingStatus.CANCELLED)
                            .set("cancelledAt", now)
                            .set("paymentCancellationNotified", false)
                            .set("rideCancellationNotificationPublished", false);

            // Return the document as it existed immediately before cancellation.
            Booking bookingBeforeCancellation = mongoTemplate.findAndModify(
                            query,
                            update,
                            FindAndModifyOptions.options().returnNew(false),
                            Booking.class);

            if (bookingBeforeCancellation == null) {
                    return false;
            }

            BookingStatus previousStatus = bookingBeforeCancellation.getStatus();

            if (previousStatus == BookingStatus.CONFIRMED) {

                    cancelBookedSeatsSafely(bookingBeforeCancellation);

            } else if (previousStatus == BookingStatus.HELD
                            || previousStatus == BookingStatus.CONFIRMING) {

                    releaseSeatsSafely(bookingBeforeCancellation);
            }

            log.info(
                            "Booking {} cancelled because ride {} was cancelled. "
                                            + "Previous booking status: {}",
                            bookingBeforeCancellation.getId(),
                            bookingBeforeCancellation.getRideId(),
                            previousStatus);

            return true;
    }
    

    private void cancelBookedSeatsSafely(Booking booking) {

            try {

                    rideServiceClient.cancelBookedSeats(
                                    booking.getRideId(),
                                    booking.getHoldId(),
                                    booking.getSeatIds());

                    log.info(
                                    "Released confirmed seats for cancelled booking {}",
                                    booking.getId());

            } catch (Exception exception) {

                    log.error(
                                    "Could not release confirmed seats for cancelled "
                                                    + "booking {}. Ride ID: {}",
                                    booking.getId(),
                                    booking.getRideId(),
                                    exception);
            }
    }

    private void releaseSeatsSafely(Booking booking) {

        try {

            rideServiceClient.releaseSeats(
                    booking.getRideId(),
                    booking.getHoldId(),
                    booking.getSeatIds());

        } catch (Exception exception) {

            // The ride is already cancelled. Its seats cannot be booked.
            // Log the failure for operational visibility.
            log.warn(
                    "Could not release temporary seats for cancelled "
                            + "booking {}. Ride ID: {}",
                    booking.getId(),
                    booking.getRideId(),
                    exception);
        }
    }

    @Scheduled(fixedDelay = 5000)
    public void retryPaymentCancellationNotifications() {

            List<Booking> pendingBookings = bookingRepository
                            .findByStatusAndPaymentCancellationNotifiedFalse(
                                            BookingStatus.CANCELLED);

            for (Booking booking : pendingBookings) {

                    try {

                            eventPublisher.publish(booking.getId());

                            Query query = new Query(
                                            new Criteria().andOperator(
                                                            Criteria.where("_id").is(booking.getId()),
                                                            Criteria.where("status")
                                                                            .is(BookingStatus.CANCELLED),
                                                            Criteria.where("paymentCancellationNotified")
                                                                            .is(false)));

                            Update update = new Update()
                                            .set("paymentCancellationNotified", true);

                            mongoTemplate.updateFirst(
                                            query,
                                            update,
                                            Booking.class);

                            log.info(
                                            "Payment cancellation event published for booking {}",
                                            booking.getId());

                    } catch (Exception exception) {

                            log.error(
                                            "Could not publish payment cancellation event "
                                                            + "for booking {}. It will be retried.",
                                            booking.getId(),
                                            exception);
                    }
            }
    }

}
