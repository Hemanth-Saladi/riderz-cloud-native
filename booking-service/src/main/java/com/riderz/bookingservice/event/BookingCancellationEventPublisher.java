package com.riderz.bookingservice.event;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.riderz.bookingservice.config.RabbitMQConfig;

@Component
public class BookingCancellationEventPublisher {

    public static final String ROUTING_KEY =
            "booking.cancelled";

    private final RabbitTemplate rabbitTemplate;

    public BookingCancellationEventPublisher(
            RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(String bookingId) {

        BookingCancelledEvent event =
                new BookingCancelledEvent(
                        ROUTING_KEY,
                        bookingId);

        CorrelationData correlationData =
                new CorrelationData(UUID.randomUUID().toString());

        try {

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.BOOKING_EXCHANGE,
                    ROUTING_KEY,
                    event,
                    correlationData);

            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(
                            5,
                            TimeUnit.SECONDS);

            if (!confirm.ack()) {
                throw new IllegalStateException(
                        "RabbitMQ rejected booking cancellation event: "
                                + confirm.reason());
            }

            if (correlationData.getReturned() != null) {
                throw new IllegalStateException(
                        "Booking cancellation event was returned by RabbitMQ");
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while waiting for RabbitMQ confirmation",
                    exception);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not publish booking cancellation event for "
                            + bookingId,
                    exception);
        }
    }
}
