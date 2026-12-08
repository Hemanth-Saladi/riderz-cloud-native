package com.riderz.paymentservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.riderz.paymentservice.config.PaymentRabbitMQConfig;
import com.riderz.paymentservice.dto.BookingCancelledEvent;
import com.riderz.paymentservice.service.PaymentCancellationService;

@Component
public class BookingCancellationListener {

    private static final Logger log =
            LoggerFactory.getLogger(BookingCancellationListener.class);

    private final PaymentCancellationService cancellationService;

    public BookingCancellationListener(
            PaymentCancellationService cancellationService) {
        this.cancellationService = cancellationService;
    }

    @RabbitListener(
            queues = PaymentRabbitMQConfig.PAYMENT_CANCELLATION_QUEUE)
    public void handleBookingCancellation(
            BookingCancelledEvent event) {

        if (event == null
                || event.bookingId() == null
                || event.bookingId().isBlank()) {

            throw new IllegalArgumentException(
                    "Invalid booking cancellation event");
        }

        log.info(
                "Received booking cancellation event for booking {}",
                event.bookingId());

        cancellationService.processBookingCancellation(
                event.bookingId());
    }
}
