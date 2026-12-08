package com.riderz.paymentservice.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import com.riderz.paymentservice.model.Payment;
import com.riderz.paymentservice.model.PaymentCancellationMarker;
import com.riderz.paymentservice.model.PaymentMethod;
import com.riderz.paymentservice.model.PaymentStatus;

@Service
public class PaymentCancellationService {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentCancellationService.class);

    private final MongoTemplate mongoTemplate;

    public PaymentCancellationService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public boolean isBookingCancelled(String bookingId) {

        if (bookingId == null || bookingId.isBlank()) {
            return false;
        }

        return mongoTemplate.exists(
                new Query(Criteria.where("_id").is(bookingId)),
                PaymentCancellationMarker.class);
    }

    public void processBookingCancellation(String bookingId) {

        if (bookingId == null || bookingId.isBlank()) {
            throw new IllegalArgumentException(
                    "Booking ID is required");
        }

        LocalDateTime now = LocalDateTime.now();

        // Record cancellation even if the payment does not exist yet.
        Query markerQuery = new Query(
                Criteria.where("_id").is(bookingId));

        Update markerUpdate = new Update()
                .setOnInsert("cancelledAt", now);

        mongoTemplate.upsert(
                markerQuery,
                markerUpdate,
                PaymentCancellationMarker.class);

        // Cancel only an outstanding Pay to Driver obligation.
        Query paymentQuery = new Query(
                new Criteria().andOperator(
                        Criteria.where("bookingId").is(bookingId),
                        Criteria.where("paymentMethod")
                                .is(PaymentMethod.PAY_TO_RIDER),
                        Criteria.where("status")
                                .is(PaymentStatus.PENDING)
                )
        );

        Update paymentUpdate = new Update()
                .set("status", PaymentStatus.CANCELLED)
                .set("processedAt", now)
                // The booking has already been cancelled.
                // Do not retry an obsolete payment callback.
                .set("bookingNotified", true)
                .set("notificationPublished", false);

        Payment cancelledPayment = mongoTemplate.findAndModify(
                paymentQuery,
                paymentUpdate,
                FindAndModifyOptions.options().returnNew(true),
                Payment.class);

        if (cancelledPayment != null) {

            log.info(
                    "Outstanding Pay to Driver payment cancelled. "
                            + "Booking ID: {}, Payment ID: {}, Amount: {} {}",
                    bookingId,
                    cancelledPayment.getId(),
                    cancelledPayment.getAmount(),
                    cancelledPayment.getCurrency());

        } else {

            log.info(
                    "Booking cancellation recorded for {}. "
                            + "No pending Pay to Driver payment required updating.",
                    bookingId);
        }
    }
}
