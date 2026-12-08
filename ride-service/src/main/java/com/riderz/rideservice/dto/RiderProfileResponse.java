package com.riderz.rideservice.dto;

import java.util.List;

public class RiderProfileResponse {

    private String vehicleName;
    private int seatingCapacity;
    private List<String> amenities;
    private String fixedPickupLocation;
    private boolean identitySubmitted;
    private boolean profileCompleted;

    public String getVehicleName() {
        return vehicleName;
    }

    public int getSeatingCapacity() {
        return seatingCapacity;
    }

    public List<String> getAmenities() {
        return amenities;
    }

    public String getFixedPickupLocation() {
        return fixedPickupLocation;
    }

    public boolean isIdentitySubmitted() {
        return identitySubmitted;
    }

    public boolean isProfileCompleted() {
        return profileCompleted;
    }
}