package com.riderz.userservice.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class RiderProfileRequest {

    private String demoIdentityNumber;

    @NotBlank(message = "Vehicle name is required")
    private String vehicleName;

    @NotNull(message = "Seating capacity is required")
    private Integer seatingCapacity;

    private List<String> amenities;

    private String fixedPickupLocation;

    @Pattern(
        regexp = "^$|^[0-9]{12}$",
        message = "Demo identity number must contain exactly 12 digits"
    )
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

    public Integer getSeatingCapacity() {
        return seatingCapacity;
    }

    public void setSeatingCapacity(Integer seatingCapacity) {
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
}
