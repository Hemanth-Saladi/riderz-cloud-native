package com.riderz.bookingservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.riderz.bookingservice.config.RabbitMQConfig;
import com.riderz.bookingservice.service.BookingCompletionService;
import com.riderz.bookingservice.service.RideCancellationService;
import com.riderz.bookingservice.repository.BookingRepository;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingStatus;

@Component
public class RideCancellationListener {

    private static final Logger log =
            LoggerFactory.getLogger(RideCancellationListener.class);

    private final RideCancellationService cancellationService;
    private final BookingCompletionService completionService;
    private final BookingRepository bookingRepository;
    private final BookingNotificationPublisher notificationPublisher;

    public RideCancellationListener(
            RideCancellationService cancellationService,
            BookingCompletionService completionService,
            BookingRepository bookingRepository,
            BookingNotificationPublisher notificationPublisher) {

        this.cancellationService = cancellationService;
        this.completionService = completionService;
        this.bookingRepository = bookingRepository;
        this.notificationPublisher = notificationPublisher;
    }

    @RabbitListener(queues = RabbitMQConfig.BOOKING_QUEUE)
    public void handleRideEvent(RideEvent event) {

        if (event == null
                || event.getRideId() == null
                || event.getRideId().isBlank()
                || event.getEventType() == null) {

            log.error("Received invalid ride event");
            throw new IllegalArgumentException("Invalid ride event");
        }

        if ("ride.cancelled".equals(event.getEventType())) {

            log.info(
                    "Received ride cancellation event for ride {}",
                    event.getRideId());

            cancellationService.processCancellation(event.getRideId());
            return;
        }

        if ("ride.started".equals(event.getEventType())) {
            log.info("Received ride start event for ride {}", event.getRideId());
            publishLifecycleNotifications(event.getRideId(), false);
            return;
        }

        if ("ride.completed".equals(event.getEventType())) {

            log.info(
                    "Received ride completion event for ride {}",
                    event.getRideId());

            completionService.processCompletion(event.getRideId());
            publishLifecycleNotifications(event.getRideId(), true);
            return;
        }

        log.warn(
                "Ignoring unsupported ride event type: {}",
                event.getEventType());
    }

    private void publishLifecycleNotifications(
            String rideId,
            boolean completed) {

        for (Booking booking : bookingRepository.findByRideId(rideId)) {
            if (booking.getPassengerEmail() == null
                    || booking.getPassengerEmail().isBlank()) {
                continue;
            }

            if (completed && booking.getStatus() != BookingStatus.COMPLETED) {
                continue;
            }

            if (!completed && booking.getStatus() != BookingStatus.CONFIRMED) {
                continue;
            }

            if (completed) {
                notificationPublisher.publishRideCompleted(booking);
            } else {
                notificationPublisher.publishRideStarted(booking);
            }
        }
    }
}