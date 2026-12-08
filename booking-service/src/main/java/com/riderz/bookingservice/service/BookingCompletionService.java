package com.riderz.bookingservice.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingStatus;

@Service
public class BookingCompletionService {

    private static final Logger log =
            LoggerFactory.getLogger(BookingCompletionService.class);

    private final MongoTemplate mongoTemplate;

    public BookingCompletionService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public void processCompletion(String rideId) {

        if (rideId == null || rideId.isBlank()) {
            throw new IllegalArgumentException(
                    "Ride ID is required");
        }

        LocalDateTime completedAt = LocalDateTime.now();

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("rideId").is(rideId),
                        Criteria.where("status")
                                .is(BookingStatus.CONFIRMED)
                )
        );

        Update update = new Update()
                .set("status", BookingStatus.COMPLETED)
                .set("completedAt", completedAt);

        var result = mongoTemplate.updateMulti(
                query,
                update,
                Booking.class);

        log.info(
                "Ride completion processed for ride {}. "
                        + "Bookings completed: {}",
                rideId,
                result.getModifiedCount());
    }
}