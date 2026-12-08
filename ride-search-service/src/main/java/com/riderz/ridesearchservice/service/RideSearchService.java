package com.riderz.ridesearchservice.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.ridesearchservice.dto.RideEvent;
import com.riderz.ridesearchservice.dto.RideSearchResponse;
import com.riderz.ridesearchservice.dto.RideSearchResponse.SeatOption;
import com.riderz.ridesearchservice.dto.RideSearchResponse.SeatState;
import com.riderz.ridesearchservice.model.RideSearchDocument;

@Service
public class RideSearchService {

    private final MongoTemplate mongoTemplate;

    public RideSearchService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public List<RideSearchResponse> searchRides(
            String source,
            String destination,
            LocalDate date,
            int requiredSeats,
            BigDecimal maxFare,
            LocalTime departureAfter,
            LocalTime departureBefore) {

        validateSearchRequest(
                source,
                destination,
                requiredSeats,
                maxFare,
                date,
                departureAfter,
                departureBefore
        );

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime startTime = now;
        LocalDateTime endTime = null;

        if (date != null) {

            LocalDateTime dateStart = date.atStartOfDay();
            LocalDateTime dateEnd = date.plusDays(1).atStartOfDay();

            if (dateStart.isAfter(startTime)) {
                startTime = dateStart;
            }

            endTime = dateEnd;
        }

        if (departureAfter != null) {

            LocalDateTime requestedStart =
                    date.atTime(departureAfter);

            if (requestedStart.isAfter(startTime)) {
                startTime = requestedStart;
            }
        }

        if (departureBefore != null) {

            LocalDateTime requestedEnd =
                    date.atTime(departureBefore);

            if (endTime == null ||
                    requestedEnd.isBefore(endTime)) {

                endTime = requestedEnd;
            }
        }

        if (endTime != null &&
                !startTime.isBefore(endTime)) {

            return List.of();
        }

        List<Criteria> conditions = new ArrayList<>();

        conditions.add(
                Criteria.where("status").is("PUBLISHED")
        );

        if (source != null && !source.isBlank()) {
            conditions.add(
                    Criteria.where("pickupLocation")
                            .regex(
                                    "^" + Pattern.quote(source.trim()) + "$",
                                    "i"
                            )
            );
        }

        if (destination != null && !destination.isBlank()) {
            conditions.add(
                    Criteria.where("dropLocation")
                            .regex(
                                    "^" + Pattern.quote(destination.trim()) + "$",
                                    "i"
                            )
            );
        }

        Criteria departureCriteria =
                Criteria.where("departureTime").gte(startTime);

        if (endTime != null) {
            departureCriteria.lt(endTime);
        }

        conditions.add(departureCriteria);

        Query query = new Query(
                new Criteria().andOperator(
                        conditions.toArray(new Criteria[0])
                )
        );

        query.with(
                Sort.by(Sort.Direction.ASC, "departureTime")
        );

        List<RideSearchDocument> rides =
                mongoTemplate.find(
                        query,
                        RideSearchDocument.class
                );

        return rides.stream()

                .map(ride -> createResponse(ride, maxFare))

                .filter(response ->
                        response.availableSeats() >= requiredSeats)

                .toList();
    }

    private RideSearchResponse createResponse(
            RideSearchDocument ride,
            BigDecimal maxFare) {

        List<SeatOption> availableOptions =
                getAvailableSeatOptions(ride);

        if (maxFare != null) {

            availableOptions = availableOptions.stream()
                    .filter(seat ->
                            seat.price().compareTo(maxFare) <= 0)
                    .toList();
        }

        return new RideSearchResponse(
                ride.id(),
                ride.riderId(),
                ride.vehicleName(),
                ride.vehicleSeatingCapacity(),
                ride.amenities(),
                ride.pickupLocation(),
                ride.dropLocation(),
                ride.departureTime(),
                ride.offeredSeats(),
                availableOptions.size(),
                ride.pricePerSeat(),
                ride.pricingMode(),
                availableOptions,
                getSeatStates(ride)
        );
    }

    private List<SeatState> getSeatStates(RideSearchDocument ride) {
        if (ride.seats() == null || ride.seats().isEmpty()) {
            return List.of();
        }

        return ride.seats().entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .map(entry -> new SeatState(
                        entry.getKey(),
                        entry.getValue().status(),
                        entry.getValue().price(),
                        entry.getValue().holdExpiresAt()))
                .sorted(Comparator.comparing(SeatState::seatId))
                .toList();
    }

    private List<SeatOption> getAvailableSeatOptions(
            RideSearchDocument ride) {

        List<SeatOption> availableOptions =
                new ArrayList<>();

        Map<String, RideEvent.SeatSnapshot> seats =
                ride.seats();

        if (seats == null || seats.isEmpty()) {
            return availableOptions;
        }

        for (Map.Entry<String, RideEvent.SeatSnapshot> entry
                : seats.entrySet()) {

            String seatId = entry.getKey();

            RideEvent.SeatSnapshot seat = entry.getValue();

            if (seat == null ||
                    !"AVAILABLE".equalsIgnoreCase(seat.status())) {

                continue;
            }

            BigDecimal price = getSeatPrice(
                    ride,
                    seatId,
                    seat
            );

            if (price == null || price.signum() < 0) {
                continue;
            }

            availableOptions.add(
                    new SeatOption(seatId, price)
            );
        }

        availableOptions.sort(
                Comparator.comparing(SeatOption::seatId)
        );

        return availableOptions;
    }

    private BigDecimal getSeatPrice(
            RideSearchDocument ride,
            String seatId,
            RideEvent.SeatSnapshot seat) {

        if ("COMMON".equalsIgnoreCase(ride.pricingMode())) {

            return ride.pricePerSeat() != null
                    ? ride.pricePerSeat()
                    : seat.price();
        }

        if ("INDIVIDUAL".equalsIgnoreCase(ride.pricingMode())) {

            BigDecimal individualPrice =
                    ride.seatPrices() == null
                            ? null
                            : ride.seatPrices().get(seatId);

            return individualPrice != null
                    ? individualPrice
                    : seat.price();
        }

        return null;
    }

    private void validateSearchRequest(
            String source,
            String destination,
            int requiredSeats,
            BigDecimal maxFare,
            LocalDate date,
            LocalTime departureAfter,
            LocalTime departureBefore) {

        boolean hasSource = source != null && !source.isBlank();
        boolean hasDestination = destination != null && !destination.isBlank();

        if (hasSource && hasDestination
                && source.trim().equalsIgnoreCase(destination.trim())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source and destination cannot be the same"
            );
        }

        if (requiredSeats < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one seat must be requested"
            );
        }

        if (maxFare != null && maxFare.signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Maximum fare cannot be negative"
            );
        }

        if (date == null &&
                (departureAfter != null ||
                        departureBefore != null)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Travel date is required when filtering departure time"
            );
        }

        if (departureAfter != null &&
                departureBefore != null &&
                !departureAfter.isBefore(departureBefore)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Departure start time must be before end time"
            );
        }
    }
}
