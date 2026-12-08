package com.riderz.rideservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.riderz.rideservice.model.RideStatus;
import com.riderz.rideservice.model.Seat;
import com.riderz.rideservice.model.PricingMode;

public class RideResponse {

    private String id;
    private String riderId;

    private String vehicleName;
    private int vehicleSeatingCapacity;
    private List<String> amenities;

    private String pickupLocation;
    private String dropLocation;

    private LocalDateTime departureTime;

    private int offeredSeats;
    private int availableSeats;

    private BigDecimal pricePerSeat;
    private PricingMode pricingMode;
    private Map<String, BigDecimal> seatPrices;
    private Map<String, Seat> seats;

    private RideStatus status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public RideResponse(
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
            PricingMode pricingMode,
            Map<String, BigDecimal> seatPrices,
            Map<String, Seat> seats,
            RideStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.riderId = riderId;
        this.vehicleName = vehicleName;
        this.vehicleSeatingCapacity = vehicleSeatingCapacity;
        this.amenities = amenities;
        this.pickupLocation = pickupLocation;
        this.dropLocation = dropLocation;
        this.departureTime = departureTime;
        this.offeredSeats = offeredSeats;
        this.availableSeats = availableSeats;
        this.pricePerSeat = pricePerSeat;
        this.pricingMode = pricingMode;
        this.seatPrices = seatPrices;
        this.seats = seats;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public String getRiderId() {
        return riderId;
    }

    public String getVehicleName() {
        return vehicleName;
    }

    public int getVehicleSeatingCapacity() {
        return vehicleSeatingCapacity;
    }

    public List<String> getAmenities() {
        return amenities;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public String getDropLocation() {
        return dropLocation;
    }

    public LocalDateTime getDepartureTime() {
        return departureTime;
    }

    public int getOfferedSeats() {
        return offeredSeats;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public BigDecimal getPricePerSeat() {
        return pricePerSeat;
    }

    public PricingMode getPricingMode() {
        return pricingMode;
    }

    public Map<String, BigDecimal> getSeatPrices() {
        return seatPrices;
    }

    public RideStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public Map<String, Seat> getSeats() {
        return seats;
    }
    
}
