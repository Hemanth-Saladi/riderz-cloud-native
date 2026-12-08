package com.riderz.paymentservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import com.riderz.paymentservice.client.BookingServiceClient;
import com.riderz.paymentservice.dto.BookingPaymentDetails;
import com.riderz.paymentservice.dto.BookingPaymentResultRequest;
import com.riderz.paymentservice.dto.PaymentRequest;
import com.riderz.paymentservice.dto.PaymentResponse;
import com.riderz.paymentservice.model.Payment;
import com.riderz.paymentservice.model.PaymentMethod;
import com.riderz.paymentservice.model.PaymentStatus;
import com.riderz.paymentservice.repository.PaymentRepository;

@Service
public class PaymentService {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final BookingServiceClient bookingServiceClient;
    private final PaymentCancellationService paymentCancellationService;
    private final MongoTemplate mongoTemplate;

    public PaymentService(
            PaymentRepository paymentRepository,
            BookingServiceClient bookingServiceClient,
            PaymentCancellationService paymentCancellationService,
            MongoTemplate mongoTemplate) {

        this.paymentRepository = paymentRepository;
        this.bookingServiceClient = bookingServiceClient;
        this.paymentCancellationService = paymentCancellationService;
        this.mongoTemplate = mongoTemplate;
    }

    public PaymentResponse createPayment(
            PaymentRequest request,
            String authorization,
            String passengerId) {

        if (request == null
                || request.bookingId() == null
                || request.bookingId().isBlank()
                || request.paymentMethod() == null
                || request.idempotencyKey() == null
                || request.idempotencyKey().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking ID, payment method and idempotency key are required");
        }

        if (request.paymentMethod() == PaymentMethod.ONLINE) {

                throw new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Online payments are coming soon. "
                                                + "Please use Pay to Driver.");
        }

        // Retrieve booking details from Booking Service.
        // The forwarded token ensures that the passenger owns the booking.
        BookingPaymentDetails booking =
                bookingServiceClient.getPaymentDetails(
                        request.bookingId(),
                        authorization);

        if (booking == null
                || booking.id() == null
                || !booking.id().equals(request.bookingId())
                || !passengerId.equals(booking.passengerId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Booking does not belong to the authenticated passenger");
        }

        if (paymentCancellationService.isBookingCancelled(request.bookingId())) {
                throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Booking has been cancelled. Payment cannot be created.");
        }

        // Return the original result when the same request is retried.
        Payment existing = paymentRepository
                .findByIdempotencyKey(request.idempotencyKey())
                .orElse(null);

        if (existing != null) {

            if (!existing.getBookingId().equals(request.bookingId())
                    || !existing.getPassengerId().equals(passengerId)
                    || existing.getPaymentMethod() != request.paymentMethod()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key has already been used for another request");
            }

            notifyBookingSafely(existing);

            return toResponse(existing);
        }

        validateBooking(booking);

        Payment payment = new Payment();

        payment.setBookingId(booking.id());
        payment.setPassengerId(passengerId);
        payment.setRecipientEmail(booking.passengerEmail());
        payment.setRecipientName(booking.passengerName());
        payment.setNotificationPublished(false);
        payment.setAmount(booking.totalFare());
        payment.setCurrency(booking.currency());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setIdempotencyKey(request.idempotencyKey());
        payment.setPaymentReference(
                "RZP-" + UUID.randomUUID().toString().replace("-", "")
        );
        payment.setCreatedAt(LocalDateTime.now());
        payment.setBookingNotified(false);
            // No money is transferred or collected here.
            // The actual fare is recorded as outstanding.
        payment.setStatus(PaymentStatus.PENDING);

        payment.setProcessedAt(LocalDateTime.now());

        try {
            payment = paymentRepository.save(payment);

        } catch (DuplicateKeyException exception) {

            // Another request may have won the same idempotency key.
            Payment duplicate = paymentRepository
                            .findByIdempotencyKey(request.idempotencyKey())
                            .orElseThrow(() -> exception);

            if (!duplicate.getBookingId().equals(request.bookingId())
                            || !duplicate.getPassengerId().equals(passengerId)
                            || duplicate.getPaymentMethod() != request.paymentMethod()) {

                    throw new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "Idempotency key has already been used");
            }

            // A cancellation may have arrived while this payment was being created.
            if (paymentCancellationService.isBookingCancelled(
                            duplicate.getBookingId())) {

                    paymentCancellationService.processBookingCancellation(
                                    duplicate.getBookingId());

                    duplicate = paymentRepository.findById(duplicate.getId())
                                    .orElse(duplicate);

                    return toResponse(duplicate);
            }

            notifyBookingSafely(duplicate);
            return toResponse(duplicate);
        }

        // Close the race where cancellation arrives between the initial
        // marker check and saving the payment.
        if (paymentCancellationService.isBookingCancelled(
                        payment.getBookingId())) {

                paymentCancellationService.processBookingCancellation(
                                payment.getBookingId());

                payment = paymentRepository.findById(payment.getId())
                                .orElse(payment);

                return toResponse(payment);
        }

        // Notify Booking Service. Failed notifications are retried by scheduler.
        notifyBookingSafely(payment);

        return toResponse(payment);
    }

    private void validateBooking(BookingPaymentDetails booking) {

        if (!"HELD".equals(booking.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking is not awaiting payment");
        }

        if (booking.holdExpiresAt() == null
                || !booking.holdExpiresAt().isAfter(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking seat hold has expired");
        }

        if (booking.totalFare() == null
                || booking.totalFare().signum() <= 0
                || booking.currency() == null
                || booking.currency().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has invalid fare details");
        }

        if ("SUCCESS".equals(booking.paymentStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking payment has already succeeded");
        }

        if (!"PENDING".equals(booking.paymentStatus())
                && !"FAILED".equals(booking.paymentStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking is not eligible for payment");
        }
        }

    private void notifyBookingSafely(Payment payment) {

        if (payment.isBookingNotified()) {
            return;
        }

        try {

            BookingPaymentResultRequest result =
                    new BookingPaymentResultRequest(
                            payment.getStatus(),
                            payment.getPaymentMethod());

            bookingServiceClient.reportPaymentResult(
                    payment.getBookingId(),
                    result);

            payment.setBookingNotified(true);
            paymentRepository.save(payment);

            log.info(
                    "Payment result {} delivered to Booking Service for booking {}",
                    payment.getStatus(),
                    payment.getBookingId());

        } catch (Exception exception) {

            log.error(
                    "Could not notify Booking Service for payment {}. "
                            + "It will be retried.",
                    payment.getId(),
                    exception);
        }
    }

    @Scheduled(fixedDelay = 5000)
    public void retryBookingNotifications() {

        List<Payment> pendingNotifications =
                paymentRepository.findByBookingNotifiedFalse();

        for (Payment payment : pendingNotifications) {
            notifyBookingSafely(payment);
        }
    }

    public PaymentResponse confirmPayToRiderReceived(String bookingId) {

            if (bookingId == null || bookingId.isBlank()) {
                    throw new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "Booking ID is required");
            }

            LocalDateTime now = LocalDateTime.now();

            Query query = new Query(
                            new Criteria().andOperator(
                                            Criteria.where("bookingId").is(bookingId),
                                            Criteria.where("paymentMethod").is(PaymentMethod.PAY_TO_RIDER),
                                            Criteria.where("status").is(PaymentStatus.PENDING)));

            Update update = new Update()
                            .set("status", PaymentStatus.SUCCESS)
                            .set("processedAt", now)
                            .set("bookingNotified", false)
                            .set("notificationPublished", false);

            Payment payment = mongoTemplate.findAndModify(
                            query,
                            update,
                            FindAndModifyOptions.options().returnNew(true),
                            Payment.class);

            if (payment == null) {

                    payment = paymentRepository
                                    .findByBookingIdOrderByCreatedAtDesc(bookingId)
                                    .stream()
                                    .filter(p -> p.getPaymentMethod() == PaymentMethod.PAY_TO_RIDER)
                                    .findFirst()
                                    .orElseThrow(() -> new ResponseStatusException(
                                                    HttpStatus.NOT_FOUND,
                                                    "Pay to Rider payment not found"));

                    if (payment.getStatus() != PaymentStatus.SUCCESS) {
                            throw new ResponseStatusException(
                                            HttpStatus.CONFLICT,
                                            "Payment is not pending or cannot be acknowledged");
                    }
            }

            notifyBookingSafely(payment);

            return toResponse(payment);
    }

    public List<PaymentResponse> getMyPayments(String passengerId) {

        return paymentRepository
                .findByPassengerIdOrderByCreatedAtDesc(passengerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public PaymentResponse getPayment(
            String paymentId,
            String passengerId) {

        Payment payment = paymentRepository
                .findByIdAndPassengerId(paymentId, passengerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"));

        return toResponse(payment);
    }

    private PaymentResponse toResponse(Payment payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getBookingId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getPaymentReference(),
                payment.getCreatedAt(),
                payment.getProcessedAt());
    }
}
