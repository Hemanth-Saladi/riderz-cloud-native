package com.riderz.bookingservice.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "cancelled_rides")
public class CancelledRide {

    @Id
    private String rideId;

    private LocalDateTime cancelledAt;

    public CancelledRide() {
    }

    public CancelledRide(String rideId, LocalDateTime cancelledAt) {
        this.rideId = rideId;
        this.cancelledAt = cancelledAt;
    }

    public String getRideId() {
        return rideId;
    }

    public void setRideId(String rideId) {
        this.rideId = rideId;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
}
