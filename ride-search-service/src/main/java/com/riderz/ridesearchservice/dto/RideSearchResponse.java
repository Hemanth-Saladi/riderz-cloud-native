package com.riderz.ridesearchservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RideSearchResponse(

        String rideId,
        String riderId,

        String vehicleName,
        int vehicleSeatingCapacity,

        List<String> amenities,

        String pickupLocation,
        String dropLocation,

        LocalDateTime departureTime,

        int offeredSeats,
        int availableSeats,

        BigDecimal pricePerSeat,
        String pricingMode,

        List<SeatOption> availableSeatOptions,
        List<SeatState> seatStates

) {

    public record SeatOption(
            String seatId,
            BigDecimal price
    ) {
    }

    public record SeatState(
            String seatId,
            String status,
            BigDecimal price,
            LocalDateTime holdExpiresAt
    ) {
    }
}
