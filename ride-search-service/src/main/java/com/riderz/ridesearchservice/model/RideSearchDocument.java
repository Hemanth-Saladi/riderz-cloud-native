package com.riderz.ridesearchservice.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import com.riderz.ridesearchservice.dto.RideEvent;

@Document(collection = "searchable_rides")
public record RideSearchDocument(

        @Id
        String id,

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

        Map<String, RideEvent.SeatSnapshot> seats,

        String status,

        LocalDateTime updatedAt

) {
}
