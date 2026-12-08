package com.riderz.ridesearchservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record RideEvent(

        String eventType,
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
        Map<String, BigDecimal> seatPrices,
        Map<String, SeatSnapshot> seats,
        String status,
        LocalDateTime updatedAt

) {

    public record SeatSnapshot(
            String seatId,
            String status,
            BigDecimal price,
            LocalDateTime holdExpiresAt
    ) {
    }
}
