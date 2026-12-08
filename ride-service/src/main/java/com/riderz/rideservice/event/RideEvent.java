package com.riderz.rideservice.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.riderz.rideservice.model.PricingMode;
import com.riderz.rideservice.model.Ride;
import com.riderz.rideservice.model.RideStatus;
import com.riderz.rideservice.model.Seat;

public class RideEvent {

    private String eventType;
    private String rideId;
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
    private LocalDateTime updatedAt;

    public RideEvent() {
    }

    public RideEvent(String eventType, Ride ride) {
        this.eventType = eventType;
        this.rideId = ride.getId();
        this.riderId = ride.getRiderId();
        this.vehicleName = ride.getVehicleName();
        this.vehicleSeatingCapacity = ride.getVehicleSeatingCapacity();
        this.amenities = ride.getAmenities();
        this.pickupLocation = ride.getPickupLocation();
        this.dropLocation = ride.getDropLocation();
        this.departureTime = ride.getDepartureTime();
        this.offeredSeats = ride.getOfferedSeats();
        this.availableSeats = ride.getAvailableSeats();
        this.pricePerSeat = ride.getPricePerSeat();
        this.pricingMode = ride.getPricingMode();
        this.seatPrices = ride.getSeatPrices();
        this.seats = ride.getSeats();
        this.status = ride.getStatus();
        this.updatedAt = ride.getUpdatedAt();
    }

    public String getEventType() { return eventType; }
    public String getRideId() { return rideId; }
    public String getRiderId() { return riderId; }
    public String getVehicleName() { return vehicleName; }
    public int getVehicleSeatingCapacity() { return vehicleSeatingCapacity; }
    public List<String> getAmenities() { return amenities; }
    public String getPickupLocation() { return pickupLocation; }
    public String getDropLocation() { return dropLocation; }
    public LocalDateTime getDepartureTime() { return departureTime; }
    public int getOfferedSeats() { return offeredSeats; }
    public int getAvailableSeats() { return availableSeats; }
    public BigDecimal getPricePerSeat() { return pricePerSeat; }
    public PricingMode getPricingMode() { return pricingMode; }
    public Map<String, BigDecimal> getSeatPrices() { return seatPrices; }
    public Map<String, Seat> getSeats() { return seats; }
    public RideStatus getStatus() { return status; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}