package com.riderz.bookingservice.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.riderz.bookingservice.event.BookingNotificationPublisher;
import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingStatus;
import com.riderz.bookingservice.repository.BookingRepository;

@Component
public class BookingNotificationScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(BookingNotificationScheduler.class);

    private final BookingRepository bookingRepository;
    private final BookingNotificationPublisher notificationPublisher;
    private final MongoTemplate mongoTemplate;

    public BookingNotificationScheduler(
            BookingRepository bookingRepository,
            BookingNotificationPublisher notificationPublisher,
            MongoTemplate mongoTemplate) {

        this.bookingRepository = bookingRepository;
        this.notificationPublisher = notificationPublisher;
        this.mongoTemplate = mongoTemplate;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingBookingNotifications() {

        publishConfirmationNotifications();
        publishRideCancellationNotifications();
    }

    private void publishConfirmationNotifications() {

        List<Booking> bookings = bookingRepository
                .findByStatusAndConfirmationNotificationPublishedFalseAndPassengerEmailIsNotNull(
                        BookingStatus.CONFIRMED);

        for (Booking booking : bookings) {

            try {

                notificationPublisher.publishBookingConfirmed(booking);

                Query query = new Query(
                        new Criteria().andOperator(
                                Criteria.where("_id").is(booking.getId()),
                                Criteria.where("status")
                                        .is(BookingStatus.CONFIRMED),
                                Criteria.where("confirmationNotificationPublished")
                                        .is(false)
                        )
                );

                mongoTemplate.updateFirst(
                        query,
                        new Update().set(
                                "confirmationNotificationPublished", true),
                        Booking.class
                );

                log.info(
                        "Booking confirmation notification published for {}",
                        booking.getId());

            } catch (Exception exception) {

                log.error(
                        "Could not publish confirmation notification for booking {}. "
                                + "It will be retried.",
                        booking.getId(),
                        exception);
            }
        }
    }

    private void publishRideCancellationNotifications() {

        List<Booking> bookings = bookingRepository
                .findByStatusAndRideCancellationNotificationPublishedFalseAndPassengerEmailIsNotNull(
                        BookingStatus.CANCELLED);

        for (Booking booking : bookings) {

            try {

                notificationPublisher.publishRideCancelled(booking);

                Query query = new Query(
                        new Criteria().andOperator(
                                Criteria.where("_id").is(booking.getId()),
                                Criteria.where("status")
                                        .is(BookingStatus.CANCELLED),
                                Criteria.where("rideCancellationNotificationPublished")
                                        .is(false)
                        )
                );

                mongoTemplate.updateFirst(
                        query,
                        new Update().set(
                                "rideCancellationNotificationPublished", true),
                        Booking.class
                );

                log.info(
                        "Ride cancellation notification published for booking {}",
                        booking.getId());

            } catch (Exception exception) {

                log.error(
                        "Could not publish ride cancellation notification for booking {}. "
                                + "It will be retried.",
                        booking.getId(),
                        exception);
            }
        }
    }
}