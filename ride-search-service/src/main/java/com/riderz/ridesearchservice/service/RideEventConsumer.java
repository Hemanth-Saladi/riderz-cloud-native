package com.riderz.ridesearchservice.service;

import org.springframework.stereotype.Service;

import com.riderz.ridesearchservice.dto.RideEvent;
import com.riderz.ridesearchservice.model.RideSearchDocument;
import com.riderz.ridesearchservice.repository.RideSearchRepository;

@Service
public class RideEventConsumer {

    private final RideSearchRepository rideSearchRepository;

    public RideEventConsumer(
            RideSearchRepository rideSearchRepository) {

        this.rideSearchRepository = rideSearchRepository;
    }

    public void processRideEvent(RideEvent event) {

        if (event == null ||
                event.rideId() == null ||
                event.eventType() == null) {

            throw new IllegalArgumentException(
                    "Invalid ride event received");
        }

        switch (event.eventType()) {

            case "ride.published", "ride.updated" -> {

                if (!"PUBLISHED".equals(event.status())) {
                    rideSearchRepository.deleteById(event.rideId());
                    return;
                }

                RideSearchDocument document =
                        new RideSearchDocument(
                                event.rideId(),
                                event.riderId(),
                                event.vehicleName(),
                                event.vehicleSeatingCapacity(),
                                event.amenities(),
                                event.pickupLocation(),
                                event.dropLocation(),
                                event.departureTime(),
                                event.offeredSeats(),
                                event.availableSeats(),
                                event.pricePerSeat(),
                                event.pricingMode(),
                                event.seatPrices(),
                                event.seats(),
                                event.status(),
                                event.updatedAt()
                        );

                rideSearchRepository.save(document);
            }

            case "ride.cancelled", "ride.started", "ride.completed" -> {
                rideSearchRepository.deleteById(event.rideId());
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported ride event: " + event.eventType());
        }
    }
}
