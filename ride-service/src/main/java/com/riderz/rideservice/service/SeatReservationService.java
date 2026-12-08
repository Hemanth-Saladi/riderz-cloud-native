package com.riderz.rideservice.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.rideservice.model.Ride;
import com.riderz.rideservice.model.RideStatus;
import com.riderz.rideservice.model.Seat;
import com.riderz.rideservice.model.SeatStatus;

@Service
public class SeatReservationService {

    private static final int HOLD_DURATION_MINUTES = 2;

    private final MongoTemplate mongoTemplate;

    private final RideEventPublisher rideEventPublisher;

    public SeatReservationService(MongoTemplate mongoTemplate, RideEventPublisher rideEventPublisher) {
        this.mongoTemplate = mongoTemplate;
        this.rideEventPublisher = rideEventPublisher;
    }

    // HOLD SEATS

    public Map<String, Seat> holdSeats(
            String rideId,
            String holdId,
            List<String> seatIds) {

        validateRequest(holdId, seatIds);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMinutes(HOLD_DURATION_MINUTES);

        Criteria[] conditions = new Criteria[seatIds.size() + 3];

        conditions[0] = Criteria.where("_id").is(rideId);
        conditions[1] = Criteria.where("status").is(RideStatus.PUBLISHED);
        conditions[2] = Criteria.where("departureTime").gt(now);

        for (int i = 0; i < seatIds.size(); i++) {

            String seatPath = "seats." + seatIds.get(i);

            conditions[i + 3] = Criteria.where(seatPath + ".status")
                    .is(SeatStatus.AVAILABLE);
        }

        Query query = new Query(
                new Criteria().andOperator(conditions));

        Update update = new Update();

        for (String seatId : seatIds) {

            String seatPath = "seats." + seatId;

            update.set(seatPath + ".status", SeatStatus.HELD);
            update.set(seatPath + ".holdId", holdId);
            update.set(seatPath + ".holdExpiresAt", expiresAt);
        }

        update.inc("availableSeats", -seatIds.size());
        update.set("updatedAt", now);

        Ride updatedRide = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Ride.class);

        if (updatedRide == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "One or more requested seats are unavailable");
        }
        publishRideUpdate(updatedRide);

        return updatedRide.getSeats();
    }

    // CONFIRM SEATS - IDEMPOTENT

    public Map<String, Seat> confirmSeats(
            String rideId,
            String holdId,
            List<String> seatIds) {

        validateRequest(holdId, seatIds);

        LocalDateTime now = LocalDateTime.now();

        Criteria[] conditions = new Criteria[seatIds.size() + 3];

        conditions[0] = Criteria.where("_id").is(rideId);
        conditions[1] = Criteria.where("status").is(RideStatus.PUBLISHED);
        conditions[2] = Criteria.where("departureTime").gt(now);

        for (int i = 0; i < seatIds.size(); i++) {

            String seatPath = "seats." + seatIds.get(i);

            conditions[i + 3] = new Criteria().orOperator(

                    // First attempt: seat is held by this booking
                    // and the temporary hold has not expired.
                    new Criteria().andOperator(
                            Criteria.where(seatPath + ".status")
                                    .is(SeatStatus.HELD),

                            Criteria.where(seatPath + ".holdId")
                                    .is(holdId),

                            Criteria.where(seatPath + ".holdExpiresAt")
                                    .gt(now)
                    ),

                    // Retry: this booking already confirmed the seat.
                    new Criteria().andOperator(
                            Criteria.where(seatPath + ".status")
                                    .is(SeatStatus.BOOKED),

                            Criteria.where(seatPath + ".holdId")
                                    .is(holdId)
                    )
            );
        }

        Query query = new Query(
                new Criteria().andOperator(conditions));

        Update update = new Update();

        for (String seatId : seatIds) {

            String seatPath = "seats." + seatId;

            update.set(seatPath + ".status", SeatStatus.BOOKED);

            // Preserve holdId as the permanent booking reference.
            update.unset(seatPath + ".holdExpiresAt");
        }

        update.set("updatedAt", now);

        Ride updatedRide = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Ride.class);

        if (updatedRide == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat hold is invalid, expired, or belongs to another booking");
        }
        publishRideUpdate(updatedRide);

        return updatedRide.getSeats();
    }

    // CANCEL CONFIRMED BOOKED SEATS

    public Map<String, Seat> cancelBookedSeats(
            String rideId,
            String holdId,
            List<String> seatIds) {

        validateRequest(holdId, seatIds);

        LocalDateTime now = LocalDateTime.now();

        Criteria[] conditions = new Criteria[seatIds.size() + 3];

        conditions[0] = Criteria.where("_id").is(rideId);
        conditions[1] = Criteria.where("status").in(
                RideStatus.PUBLISHED,
                RideStatus.CANCELLED);
        conditions[2] = Criteria.where("departureTime").gt(now);

        for (int i = 0; i < seatIds.size(); i++) {

            String seatPath = "seats." + seatIds.get(i);

            conditions[i + 3] = new Criteria().andOperator(
                    Criteria.where(seatPath + ".status")
                            .is(SeatStatus.BOOKED),

                    Criteria.where(seatPath + ".holdId")
                            .is(holdId)
            );
        }

        Query query = new Query(
                new Criteria().andOperator(conditions));

        Update update = new Update();

        for (String seatId : seatIds) {

            String seatPath = "seats." + seatId;

            update.set(seatPath + ".status", SeatStatus.AVAILABLE);
            update.unset(seatPath + ".holdId");
            update.unset(seatPath + ".holdExpiresAt");
        }

        update.inc("availableSeats", seatIds.size());
        update.set("updatedAt", now);

        Ride updatedRide = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Ride.class);

        if (updatedRide == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booked seats could not be cancelled. "
                            + "The ride may have started or the booking may not match.");
        }
        publishRideUpdate(updatedRide);

        return updatedRide.getSeats();
    }

    // RELEASE TEMPORARY HELD SEATS

    public Map<String, Seat> releaseSeats(
            String rideId,
            String holdId,
            List<String> seatIds) {

        validateRequest(holdId, seatIds);

        Criteria[] conditions = new Criteria[seatIds.size() + 1];

        conditions[0] = Criteria.where("_id").is(rideId);

        for (int i = 0; i < seatIds.size(); i++) {

            String seatPath = "seats." + seatIds.get(i);

            conditions[i + 1] = new Criteria().andOperator(
                    Criteria.where(seatPath + ".status")
                            .is(SeatStatus.HELD),

                    Criteria.where(seatPath + ".holdId")
                            .is(holdId)
            );
        }

        Query query = new Query(
                new Criteria().andOperator(conditions));

        Update update = new Update();

        for (String seatId : seatIds) {

            String seatPath = "seats." + seatId;

            update.set(seatPath + ".status", SeatStatus.AVAILABLE);
            update.unset(seatPath + ".holdId");
            update.unset(seatPath + ".holdExpiresAt");
        }

        update.inc("availableSeats", seatIds.size());
        update.set("updatedAt", LocalDateTime.now());

        Ride updatedRide = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Ride.class);

        if (updatedRide == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat hold could not be released");
        }
        publishRideUpdate(updatedRide);

        return updatedRide.getSeats();
    }

    // VALIDATION

    private void validateRequest(
            String holdId,
            List<String> seatIds) {

        if (holdId == null || holdId.isBlank()
                || seatIds == null || seatIds.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Hold ID and at least one seat are required");
        }

        Set<String> uniqueSeats = new HashSet<>(seatIds);

        if (uniqueSeats.size() != seatIds.size()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate seat IDs are not allowed");
        }

        for (String seatId : seatIds) {

            if (seatId == null || !seatId.matches("P[1-6]")) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid passenger seat ID: " + seatId);
            }
        }
    }

    private void publishRideUpdate(Ride ride) {

            if (ride != null &&
                            ride.getStatus() == RideStatus.PUBLISHED) {

                    rideEventPublisher.publishRideEvent(
                                    "ride.updated",
                                    ride);
            }
    }
}