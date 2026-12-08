package com.riderz.rideservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.mongodb.client.result.UpdateResult;
import com.riderz.rideservice.model.Ride;
import com.riderz.rideservice.model.RideStatus;
import com.riderz.rideservice.model.Seat;
import com.riderz.rideservice.model.SeatStatus;

@Service
public class SeatHoldExpiryService {

    private static final Logger logger =
            LoggerFactory.getLogger(SeatHoldExpiryService.class);

    private final MongoTemplate mongoTemplate;
    private final RideEventPublisher rideEventPublisher;

    public SeatHoldExpiryService(
            MongoTemplate mongoTemplate,
            RideEventPublisher rideEventPublisher) {

        this.mongoTemplate = mongoTemplate;
        this.rideEventPublisher = rideEventPublisher;
    }

    @Scheduled(fixedDelay = 5000)
    public void releaseExpiredHolds() {

        logger.info("Running expired seat hold check");

        LocalDateTime now = LocalDateTime.now();

        Query query = new Query(
                Criteria.where("seats").exists(true)
        );

        List<Ride> rides = mongoTemplate.find(query, Ride.class);

        logger.info(
                "Found {} rides to inspect for expired holds",
                rides.size()
        );

        for (Ride ride : rides) {

            Map<String, Seat> seats = ride.getSeats();

            if (seats == null) {
                continue;
            }

            boolean rideUpdated = false;

            for (Map.Entry<String, Seat> entry : seats.entrySet()) {

                String seatId = entry.getKey();
                Seat seat = entry.getValue();

                logger.info(
                        "Checking ride {}, seat {}, status {}, expiry {}",
                        ride.getId(),
                        seatId,
                        seat != null ? seat.getStatus() : null,
                        seat != null ? seat.getHoldExpiresAt() : null
                );

                if (seat == null ||
                        seat.getStatus() != SeatStatus.HELD ||
                        seat.getHoldExpiresAt() == null ||
                        seat.getHoldExpiresAt().isAfter(now)) {

                    continue;
                }

                String seatPath = "seats." + seatId;

                Query expiryQuery = new Query(
                        new Criteria().andOperator(
                                Criteria.where("_id").is(ride.getId()),
                                Criteria.where(seatPath + ".status")
                                        .is(SeatStatus.HELD),
                                Criteria.where(seatPath + ".holdExpiresAt")
                                        .lte(now)
                        )
                );

                Update update = new Update()
                        .set(seatPath + ".status", SeatStatus.AVAILABLE)
                        .unset(seatPath + ".holdId")
                        .unset(seatPath + ".holdExpiresAt")
                        .inc("availableSeats", 1)
                        .set("updatedAt", now);

                UpdateResult result = mongoTemplate.updateFirst(
                        expiryQuery,
                        update,
                        Ride.class
                );

                logger.info(
                        "Expiry update for ride {}, seat {}: matched={}, modified={}",
                        ride.getId(),
                        seatId,
                        result.getMatchedCount(),
                        result.getModifiedCount()
                );

                if (result.getModifiedCount() > 0) {
                    rideUpdated = true;
                }
            }

            if (rideUpdated &&
                    ride.getStatus() == RideStatus.PUBLISHED) {

                Ride updatedRide = mongoTemplate.findById(
                        ride.getId(),
                        Ride.class
                );

                if (updatedRide != null &&
                        updatedRide.getStatus() == RideStatus.PUBLISHED) {

                    rideEventPublisher.publishRideEvent(
                            "ride.updated",
                            updatedRide
                    );
                }
            }
        }
    }
}
