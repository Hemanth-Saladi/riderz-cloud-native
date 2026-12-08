package com.riderz.bookingservice.service;

import java.time.LocalDateTime;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.bookingservice.dto.BookingPaymentResultRequest;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingPaymentMethod;
import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.model.PaymentStatus;

@Service
public class BookingPaymentService {

    private final MongoTemplate mongoTemplate;
    private final BookingConfirmationService confirmationService;

    public BookingPaymentService(
            MongoTemplate mongoTemplate,
            BookingConfirmationService confirmationService) {

        this.mongoTemplate = mongoTemplate;
        this.confirmationService = confirmationService;
    }

    public Booking applyPaymentResult(
            String bookingId,
            BookingPaymentResultRequest request) {

        if (bookingId == null || bookingId.isBlank() || request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking ID and payment result are required");
        }

        PaymentStatus paymentStatus = request.paymentStatus();
        BookingPaymentMethod paymentMethod = request.paymentMethod();

        if (paymentStatus == null || paymentMethod == null
                || paymentStatus == PaymentStatus.REFUNDED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment result");
        }

        if (paymentMethod == BookingPaymentMethod.ONLINE
                && paymentStatus == PaymentStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Online payment cannot be reported as pending");
        }

        if (paymentMethod == BookingPaymentMethod.PAY_TO_RIDER
                        && paymentStatus == PaymentStatus.SUCCESS) {

                Query completedBookingQuery = new Query(
                                new Criteria().andOperator(
                                                Criteria.where("_id").is(bookingId),
                                                Criteria.where("status").is(BookingStatus.COMPLETED),
                                                Criteria.where("paymentMethod")
                                                                .is(BookingPaymentMethod.PAY_TO_RIDER),
                                                Criteria.where("paymentStatus").is(PaymentStatus.PENDING)));

                Update completedBookingUpdate = new Update()
                                .set("paymentStatus", PaymentStatus.SUCCESS);

                Booking completedBooking = mongoTemplate.findAndModify(
                                completedBookingQuery,
                                completedBookingUpdate,
                                org.springframework.data.mongodb.core.FindAndModifyOptions
                                                .options().returnNew(true),
                                Booking.class);

                if (completedBooking != null) {
                        return completedBooking;
                }

                Booking existing = mongoTemplate.findById(bookingId, Booking.class);

                if (existing != null
                                && existing.getStatus() == BookingStatus.COMPLETED
                                && existing.getPaymentMethod() == BookingPaymentMethod.PAY_TO_RIDER
                                && existing.getPaymentStatus() == PaymentStatus.SUCCESS) {

                        return existing;
                }

                throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Completed booking cannot accept this payment result");
        }

        if (paymentMethod == BookingPaymentMethod.PAY_TO_RIDER
                && paymentStatus != PaymentStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pay to Rider must remain pending");
        }
        

        LocalDateTime now = LocalDateTime.now();

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(bookingId),
                        Criteria.where("status").is(BookingStatus.HELD),
                        Criteria.where("holdExpiresAt").gt(now)
                )
        );

        Update update = new Update()
                .set("paymentStatus", paymentStatus)
                .set("paymentMethod", paymentMethod);

        Booking updated = mongoTemplate.findAndModify(
                query,
                update,
                org.springframework.data.mongodb.core.FindAndModifyOptions
                        .options().returnNew(true),
                Booking.class);

        if (updated == null) {

            Booking existing = mongoTemplate.findById(
                    bookingId,
                    Booking.class);

            // Idempotent callback: accept an already-applied result.
            if (existing != null
                    && existing.getPaymentStatus() == paymentStatus
                    && existing.getPaymentMethod() == paymentMethod
                    && (existing.getStatus() == BookingStatus.CONFIRMING
                    || existing.getStatus() == BookingStatus.CONFIRMED)) {

                if (paymentStatus == PaymentStatus.SUCCESS
                        || paymentMethod == BookingPaymentMethod.PAY_TO_RIDER) {
                    return confirmationService.startConfirmation(bookingId);
                }

                return existing;
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking cannot accept this payment result. "
                            + "It may have expired or already changed.");
        }

        // Failed online payment leaves the booking HELD.
        // Passenger may retry while the seat hold is still valid.
        if (paymentStatus == PaymentStatus.FAILED) {
            return updated;
        }

        // Online success and Pay to Rider both confirm seats.
        return confirmationService.startConfirmation(bookingId);
    }
}
