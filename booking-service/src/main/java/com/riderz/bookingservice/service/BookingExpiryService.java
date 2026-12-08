package com.riderz.bookingservice.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.riderz.bookingservice.model.Booking;
import com.riderz.bookingservice.model.BookingStatus;

@Service
public class BookingExpiryService {

    private static final Logger log =
            LoggerFactory.getLogger(BookingExpiryService.class);

    private final MongoTemplate mongoTemplate;

    public BookingExpiryService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Scheduled(fixedDelay = 5000)
    public void expireBookings() {

        LocalDateTime now = LocalDateTime.now();

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("status").is(BookingStatus.HELD),
                        Criteria.where("holdExpiresAt").lte(now)
                )
        );

        Update update = new Update()
                .set("status", BookingStatus.EXPIRED);

        long expiredCount = mongoTemplate.updateMulti(
                query,
                update,
                Booking.class
        ).getModifiedCount();

        if (expiredCount > 0) {
            log.info("Expired {} booking(s) whose seat holds timed out",
                    expiredCount);
        }
    }
}
