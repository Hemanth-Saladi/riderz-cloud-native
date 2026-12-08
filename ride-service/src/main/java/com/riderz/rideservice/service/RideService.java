package com.riderz.rideservice.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.rideservice.dto.CreateRideRequest;
import com.riderz.rideservice.dto.RideResponse;
import com.riderz.rideservice.dto.RiderProfileResponse;
import com.riderz.rideservice.dto.UserDetailsResponse;
import com.riderz.rideservice.model.PricingMode;
import com.riderz.rideservice.model.Ride;
import com.riderz.rideservice.model.RideStatus;
import com.riderz.rideservice.repository.RideRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@Service
public class RideService {

    private final RideRepository rideRepository;
    private final UserServiceClient userServiceClient;
    private final SeatLayoutService seatLayoutService;
    private final RideEventPublisher rideEventPublisher;
    private final MongoTemplate mongoTemplate;

    public RideService(
            RideRepository rideRepository,
            UserServiceClient userServiceClient,
            SeatLayoutService seatLayoutService,
            RideEventPublisher rideEventPublisher,
            MongoTemplate mongoTemplate) {

        this.rideRepository = rideRepository;
        this.userServiceClient = userServiceClient;
        this.seatLayoutService = seatLayoutService;
        this.rideEventPublisher = rideEventPublisher;
        this.mongoTemplate = mongoTemplate;
    }

    public RideResponse createRide(CreateRideRequest request, String token) {

        UserDetailsResponse user = userServiceClient.getCurrentUser(token);
        RiderProfileResponse profile = userServiceClient.getRiderProfile(token);

        if (user == null || user.getId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Unable to identify rider");
        }

        if (profile == null || !profile.isProfileCompleted()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Complete your rider profile before creating a ride");
        }

        validatePricing(request);

        var seats = seatLayoutService.generateSeats(
                profile.getSeatingCapacity(),
                request.getOfferedSeatIds(),
                request.getPricingMode(),
                request.getPricePerSeat(),
                request.getSeatPrices());

        Ride ride = new Ride();

        ride.setRiderId(user.getId());
        ride.setVehicleName(profile.getVehicleName());
        ride.setVehicleSeatingCapacity(profile.getSeatingCapacity());
        ride.setAmenities(profile.getAmenities());
        ride.setPickupLocation(request.getPickupLocation().trim());
        ride.setDropLocation(request.getDropLocation().trim());
        ride.setDepartureTime(request.getDepartureTime());
        ride.setOfferedSeats(request.getOfferedSeatIds().size());
        ride.setAvailableSeats(request.getOfferedSeatIds().size());
        ride.setPricingMode(request.getPricingMode());

        if (request.getPricingMode() == PricingMode.COMMON) {
            ride.setPricePerSeat(request.getPricePerSeat());
            ride.setSeatPrices(new HashMap<>());
        } else {
            ride.setPricePerSeat(null);
            ride.setSeatPrices(request.getSeatPrices());
        }

        ride.setSeats(seats);
        ride.setStatus(RideStatus.DRAFT);
        ride.setCreatedAt(LocalDateTime.now());
        ride.setUpdatedAt(LocalDateTime.now());

        return convertToResponse(rideRepository.save(ride));
    }

    public List<RideResponse> getMyRides(String token) {

        UserDetailsResponse user = userServiceClient.getCurrentUser(token);

        return rideRepository.findByRiderId(user.getId())
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    public RideResponse getRide(String rideId, String token) {

        String riderId = getRiderId(token);
        Ride ride = findRide(rideId);

        verifyOwner(ride, riderId);

        return convertToResponse(ride);
    }

    public RideResponse updateRide(
            String rideId, CreateRideRequest request, String token) {

        String riderId = getRiderId(token);
        Ride ride = findRide(rideId);
        boolean wasPublished = ride.getStatus() == RideStatus.PUBLISHED;

        verifyOwner(ride, riderId);
        validateEditable(ride);
        validatePricing(request);

        RiderProfileResponse profile =
                userServiceClient.getRiderProfile(token);
        
        var seats = seatLayoutService.generateSeats(
                profile.getSeatingCapacity(),
                request.getOfferedSeatIds(),
                request.getPricingMode(),
                request.getPricePerSeat(),
                request.getSeatPrices());

        ride.setVehicleName(profile.getVehicleName());
        ride.setVehicleSeatingCapacity(profile.getSeatingCapacity());
        ride.setAmenities(profile.getAmenities());
        ride.setPickupLocation(request.getPickupLocation().trim());
        ride.setDropLocation(request.getDropLocation().trim());
        ride.setDepartureTime(request.getDepartureTime());
        ride.setOfferedSeats(request.getOfferedSeatIds().size());
        ride.setAvailableSeats(request.getOfferedSeatIds().size());
        ride.setPricingMode(request.getPricingMode());
        ride.setSeats(seats);

        if (request.getPricingMode() == PricingMode.COMMON) {
            ride.setPricePerSeat(request.getPricePerSeat());
            ride.setSeatPrices(new HashMap<>());
        } else {
            ride.setPricePerSeat(null);
            ride.setSeatPrices(request.getSeatPrices());
        }

        ride.setUpdatedAt(LocalDateTime.now());

        Ride savedRide = rideRepository.save(ride);

        if (wasPublished) {
            rideEventPublisher.publishRideEvent(
                    "ride.updated", savedRide);
        }

        return convertToResponse(savedRide);
    }

    public RideResponse publishRide(String rideId, String token) {

        String riderId = getRiderId(token);
        Ride ride = findRide(rideId);

        verifyOwner(ride, riderId);

        if (ride.getStatus() != RideStatus.DRAFT) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only draft rides can be published");
        }

        if (!ride.getDepartureTime().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Departure time must be in the future");
        }

        ride.setStatus(RideStatus.PUBLISHED);
        ride.setUpdatedAt(LocalDateTime.now());

        Ride savedRide = rideRepository.save(ride);

        // Notify Ride Search that a new ride is available
        rideEventPublisher.publishRideEvent(
                "ride.published", savedRide);

        return convertToResponse(savedRide);
    }

    
    public RideResponse cancelRide(String rideId, String token) {

        String riderId = getRiderId(token);
        Ride ride = findRide(rideId);

        verifyOwner(ride, riderId);

        if (ride.getStatus() != RideStatus.DRAFT &&
                ride.getStatus() != RideStatus.PUBLISHED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only draft or published rides can be cancelled");
        }

        LocalDateTime now = LocalDateTime.now();

        if (!ride.getDepartureTime().isAfter(now)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ride cannot be cancelled after departure time");
        }

        boolean wasPublished = ride.getStatus() == RideStatus.PUBLISHED;

        // Atomic cancellation:
        // Only cancel if the ride still has the status we originally read.
        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(rideId),
                        Criteria.where("riderId").is(riderId),
                        Criteria.where("status").is(ride.getStatus()),
                        Criteria.where("departureTime").gt(now)));

        Update update = new Update()
                .set("status", RideStatus.CANCELLED)
                .set("updatedAt", now);

        Ride savedRide = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Ride.class);

        if (savedRide == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ride could not be cancelled because its state changed. "
                            + "Please refresh and try again.");
        }

        // Notify downstream services only for previously published rides.
        if (wasPublished) {

            rideEventPublisher.publishRideEvent(
                    "ride.cancelled",
                    savedRide);
        }

        return convertToResponse(savedRide);
    }


public RideResponse startRide(String rideId, String token) {

    String riderId = getRiderId(token);

    Ride ride = findRide(rideId);

    verifyOwner(ride, riderId);

    if (ride.getStatus() != RideStatus.PUBLISHED) {

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only published rides can be started");
    }

    LocalDateTime now = LocalDateTime.now();

    Query query = new Query(
            new Criteria().andOperator(
                    Criteria.where("_id").is(rideId),
                    Criteria.where("riderId").is(riderId),
                    Criteria.where("status").is(RideStatus.PUBLISHED)
            )
    );

    Update update = new Update()
            .set("status", RideStatus.ACTIVE)
            .set("updatedAt", now);

    Ride updatedRide = mongoTemplate.findAndModify(
            query,
            update,
            FindAndModifyOptions.options().returnNew(true),
            Ride.class
    );

    if (updatedRide == null) {

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ride state changed. Refresh and try again");
    }

    rideEventPublisher.publishRideEvent(
            "ride.started",
            updatedRide);

    return convertToResponse(updatedRide);
}


public RideResponse completeRide(String rideId, String token) {

    String riderId = getRiderId(token);

    Ride ride = findRide(rideId);

    verifyOwner(ride, riderId);

    if (ride.getStatus() != RideStatus.ACTIVE) {

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only active rides can be completed");
    }

    LocalDateTime now = LocalDateTime.now();

    Query query = new Query(
            new Criteria().andOperator(
                    Criteria.where("_id").is(rideId),
                    Criteria.where("riderId").is(riderId),
                    Criteria.where("status").is(RideStatus.ACTIVE)));

    Update update = new Update()
            .set("status", RideStatus.COMPLETED)
            .set("updatedAt", now);

    Ride updatedRide = mongoTemplate.findAndModify(
            query,
            update,
            FindAndModifyOptions.options().returnNew(true),
            Ride.class);

    if (updatedRide == null) {

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ride state changed. Refresh and try again");
    }

    rideEventPublisher.publishRideEvent(
            "ride.completed",
            updatedRide);

    return convertToResponse(updatedRide);
}

    private void validatePricing(CreateRideRequest request) {

        if (request.getPricingMode() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Pricing mode is required");
        }

        if (request.getOfferedSeatIds() == null ||
                request.getOfferedSeatIds().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Select at least one seat");
        }

        if (request.getPricingMode() == PricingMode.COMMON) {

            if (request.getPricePerSeat() == null ||
                    request.getPricePerSeat().compareTo(
                            new BigDecimal("0.01")) < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Common pricing requires a valid price per seat");
            }

        } else if (request.getPricingMode() == PricingMode.INDIVIDUAL) {

            if (request.getSeatPrices() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Individual seat prices are required");
            }

            if (request.getPricePerSeat() != null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Do not provide a common price for individual pricing");
            }

            for (String seatId : request.getOfferedSeatIds()) {
                BigDecimal price = request.getSeatPrices().get(seatId);

                if (price == null ||
                        price.compareTo(new BigDecimal("0.01")) < 0) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Valid price required for seat " + seatId);
                }
            }

            for (String seatId : request.getSeatPrices().keySet()) {
                if (!request.getOfferedSeatIds().contains(seatId)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Price supplied for a seat that is not offered: " + seatId);
                }
            }
        }
    }

    private String getRiderId(String token) {
        UserDetailsResponse user = userServiceClient.getCurrentUser(token);

        if (user == null || user.getId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Unable to identify rider");
        }

        return user.getId();
    }

    private Ride findRide(String rideId) {
        return rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ride not found"));
    }

    private void verifyOwner(Ride ride, String riderId) {
        if (!ride.getRiderId().equals(riderId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to manage this ride");
        }
    }

    private void validateEditable(Ride ride) {
        if (ride.getStatus() != RideStatus.DRAFT &&
                ride.getStatus() != RideStatus.PUBLISHED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This ride can no longer be edited");
        }

        if (!ride.getDepartureTime().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ride cannot be edited after departure time");
        }
    }

    private RideResponse convertToResponse(Ride ride) {
        return new RideResponse(
                ride.getId(),
                ride.getRiderId(),
                ride.getVehicleName(),
                ride.getVehicleSeatingCapacity(),
                ride.getAmenities(),
                ride.getPickupLocation(),
                ride.getDropLocation(),
                ride.getDepartureTime(),
                ride.getOfferedSeats(),
                ride.getAvailableSeats(),
                ride.getPricePerSeat(),
                ride.getPricingMode(),
                ride.getSeatPrices(),
                ride.getSeats(),
                ride.getStatus(),
                ride.getCreatedAt(),
                ride.getUpdatedAt());
    }
}
