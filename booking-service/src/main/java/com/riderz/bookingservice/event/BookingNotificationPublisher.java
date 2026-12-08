package com.riderz.bookingservice.event;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.riderz.bookingservice.config.RabbitMQConfig;
import com.riderz.bookingservice.dto.NotificationEvent;
import com.riderz.bookingservice.model.Booking;

@Component
public class BookingNotificationPublisher {

    private final RabbitTemplate rabbitTemplate;

    public BookingNotificationPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishBookingConfirmed(Booking booking) {

        NotificationEvent event = new NotificationEvent(
                "booking:" + booking.getId() + ":confirmed",
                "booking.confirmed",
                booking.getPassengerEmail(),
                booking.getPassengerName(),
                booking.getPassengerId(),
                booking.getId(),
                booking.getRideId(),
                null,
                null,
                null,
                null,
                booking.getSeatIds(),
                booking.getTotalFare(),
                booking.getCurrency(),
                booking.getPaymentMethod() == null
                        ? null
                        : booking.getPaymentMethod().name(),
                booking.getPaymentStatus() == null
                        ? null
                        : booking.getPaymentStatus().name(),
                null,
                null,
                booking.getConfirmedAt() == null
                        ? LocalDateTime.now()
                        : booking.getConfirmedAt()
        );

        publish(event, "booking.confirmed");
    }

    public void publishRideCancelled(Booking booking) {

        NotificationEvent event = new NotificationEvent(
                "booking:" + booking.getId() + ":ride-cancelled",
                "ride.cancelled",
                booking.getPassengerEmail(),
                booking.getPassengerName(),
                booking.getPassengerId(),
                booking.getId(),
                booking.getRideId(),
                null,
                null,
                null,
                null,
                booking.getSeatIds(),
                booking.getTotalFare(),
                booking.getCurrency(),
                null,
                null,
                null,
                null,
                booking.getCancelledAt() == null
                        ? LocalDateTime.now()
                        : booking.getCancelledAt()
        );

        publish(event, "ride.cancelled");
    }

    public void publishRideStarted(Booking booking) {
        NotificationEvent event = new NotificationEvent(
                "booking:" + booking.getId() + ":ride-started",
                "ride.started",
                booking.getPassengerEmail(),
                booking.getPassengerName(),
                booking.getPassengerId(),
                booking.getId(),
                booking.getRideId(),
                null,
                booking.getPickupLocation(),
                null,
                null,
                booking.getSeatIds(),
                booking.getTotalFare(),
                booking.getCurrency(),
                null,
                null,
                null,
                null,
                LocalDateTime.now()
        );
        publish(event, "ride.started");
    }

    public void publishRideCompleted(Booking booking) {
        NotificationEvent event = new NotificationEvent(
                "booking:" + booking.getId() + ":ride-completed",
                "ride.completed",
                booking.getPassengerEmail(),
                booking.getPassengerName(),
                booking.getPassengerId(),
                booking.getId(),
                booking.getRideId(),
                null,
                booking.getPickupLocation(),
                null,
                null,
                booking.getSeatIds(),
                booking.getTotalFare(),
                booking.getCurrency(),
                null,
                null,
                null,
                null,
                LocalDateTime.now()
        );
        publish(event, "ride.completed");
    }

    private void publish(
            NotificationEvent event,
            String routingKey) {

        if (event.recipientEmail() == null
                || event.recipientEmail().isBlank()) {

            throw new IllegalStateException(
                    "Passenger email is missing for booking "
                            + event.bookingId());
        }

        CorrelationData correlationData =
                new CorrelationData(UUID.randomUUID().toString());

        try {

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.NOTIFICATION_EXCHANGE,
                    routingKey,
                    event,
                    correlationData
            );

            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(
                            5,
                            TimeUnit.SECONDS);

            if (!confirm.ack()) {
                throw new IllegalStateException(
                        "RabbitMQ rejected notification event: "
                                + confirm.reason());
            }

            if (correlationData.getReturned() != null) {
                throw new IllegalStateException(
                        "Notification event was returned by RabbitMQ");
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while publishing notification event",
                    exception);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not publish notification event "
                            + routingKey + " for booking "
                            + event.bookingId(),
                    exception);
        }
    }
}