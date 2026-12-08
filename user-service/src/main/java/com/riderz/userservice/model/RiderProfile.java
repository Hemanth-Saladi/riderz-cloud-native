package com.riderz.userservice.model;

import java.util.ArrayList;
import java.util.List;

public class RiderProfile {

    private String demoIdentityNumber;
    private String vehicleName;
    private int seatingCapacity;
    private List<String> amenities = new ArrayList<>();
    private String fixedPickupLocation;
    private boolean profileCompleted;

    public String getDemoIdentityNumber() {
        return demoIdentityNumber;
    }

    public void setDemoIdentityNumber(String demoIdentityNumber) {
        this.demoIdentityNumber = demoIdentityNumber;
    }

    public String getVehicleName() {
        return vehicleName;
    }

    public void setVehicleName(String vehicleName) {
        this.vehicleName = vehicleName;
    }

    public int getSeatingCapacity() {
        return seatingCapacity;
    }

    public void setSeatingCapacity(int seatingCapacity) {
        this.seatingCapacity = seatingCapacity;
    }

    public List<String> getAmenities() {
        return amenities;
    }

    public void setAmenities(List<String> amenities) {
        this.amenities = amenities;
    }

    public String getFixedPickupLocation() {
        return fixedPickupLocation;
    }

    public void setFixedPickupLocation(String fixedPickupLocation) {
        this.fixedPickupLocation = fixedPickupLocation;
    }

    public boolean isProfileCompleted() {
        return profileCompleted;
    }

    public void setProfileCompleted(boolean profileCompleted) {
        this.profileCompleted = profileCompleted;
    }
}
