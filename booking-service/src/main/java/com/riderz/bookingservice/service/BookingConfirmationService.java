package com.riderz.bookingservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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
import com.riderz.bookingservice.dto.RideSeatResponse;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingPaymentMethod;
import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.model.PaymentStatus;


@Service
public class BookingConfirmationService {

    private static final Logger log =
            LoggerFactory.getLogger(BookingConfirmationService.class);

    private final MongoTemplate mongoTemplate;
    private final RideServiceClient rideServiceClient;

    public BookingConfirmationService(
            MongoTemplate mongoTemplate,
            RideServiceClient rideServiceClient) {

        this.mongoTemplate = mongoTemplate;
        this.rideServiceClient = rideServiceClient;
    }

    public Booking startConfirmation(String bookingId) {

        if (bookingId == null || bookingId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking ID is required");
        }

        LocalDateTime now = LocalDateTime.now();

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(bookingId),
                        Criteria.where("status").is(BookingStatus.HELD),
                        confirmationPaymentCriteria(),
                        Criteria.where("holdExpiresAt").gt(now)
                )
        );

        Update update = new Update()
                .set("status", BookingStatus.CONFIRMING);

        Booking booking = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Booking.class
        );

        if (booking == null) {

            Booking existing = mongoTemplate.findById(
                    bookingId,
                    Booking.class);

            if (existing != null
                    && (existing.getStatus() == BookingStatus.CONFIRMING
                    || existing.getStatus() == BookingStatus.CONFIRMED)
                    && isEligibleForConfirmation(existing)) {

                if (existing.getStatus() == BookingStatus.CONFIRMING) {
                    processConfirmation(existing);
                }

                return mongoTemplate.findById(bookingId, Booking.class);
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking cannot be confirmed. Payment may be unsuccessful "
                            + "or the seat hold may have expired.");
        }

        processConfirmation(booking);

        return mongoTemplate.findById(bookingId, Booking.class);
    }

    private Criteria confirmationPaymentCriteria() {

        return new Criteria().orOperator(

                Criteria.where("paymentStatus")
                        .is(PaymentStatus.SUCCESS),

                new Criteria().andOperator(
                        Criteria.where("paymentStatus")
                                .is(PaymentStatus.PENDING),

                        Criteria.where("paymentMethod")
                                .is(BookingPaymentMethod.PAY_TO_RIDER)
                )
        );
    }

    private boolean isEligibleForConfirmation(Booking booking) {

        return booking.getPaymentStatus() == PaymentStatus.SUCCESS
                || (booking.getPaymentStatus() == PaymentStatus.PENDING
                && booking.getPaymentMethod()
                        == BookingPaymentMethod.PAY_TO_RIDER);
    }

    private void processConfirmation(Booking booking) {

        try {

            Map<String, RideSeatResponse> seats =
                    rideServiceClient.confirmSeats(
                            booking.getRideId(),
                            booking.getHoldId(),
                            booking.getSeatIds());

            for (String seatId : booking.getSeatIds()) {

                RideSeatResponse seat = seats.get(seatId);

                if (seat == null
                        || !"BOOKED".equals(seat.status())
                        || !booking.getHoldId().equals(seat.holdId())) {

                    throw new IllegalStateException(
                            "Ride Service returned invalid confirmation "
                                    + "details for seat " + seatId);
                }
            }

            Query query = new Query(
                    new Criteria().andOperator(
                            Criteria.where("_id").is(booking.getId()),
                            Criteria.where("status")
                                    .is(BookingStatus.CONFIRMING),
                            confirmationPaymentCriteria()
                    )
            );

            Update update = new Update()
                    .set("status", BookingStatus.CONFIRMED)
                    .set("confirmedAt", LocalDateTime.now())
                    .set("confirmationNotificationPublished", false);

            mongoTemplate.updateFirst(query, update, Booking.class);

            log.info(
                    "Booking {} confirmed successfully",
                    booking.getId());

        } catch (Exception exception) {

            // Remain CONFIRMING so the scheduler can retry.
            log.error(
                    "Confirmation of booking {} failed temporarily. "
                            + "It will be retried.",
                    booking.getId(),
                    exception);
        }
    }

    @Scheduled(fixedDelay = 5000)
    public void retryPendingConfirmations() {

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("status")
                                .is(BookingStatus.CONFIRMING),
                        confirmationPaymentCriteria()
                )
        );

        List<Booking> pendingBookings =
                mongoTemplate.find(query, Booking.class);

        for (Booking booking : pendingBookings) {
            processConfirmation(booking);
        }
    }
}
