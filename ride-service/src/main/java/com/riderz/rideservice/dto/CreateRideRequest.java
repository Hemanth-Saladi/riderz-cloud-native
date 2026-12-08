package com.riderz.rideservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.riderz.rideservice.model.PricingMode;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CreateRideRequest {

    @NotBlank
    private String pickupLocation;

    @NotBlank
    private String dropLocation;

    @NotNull
    @Future
    private LocalDateTime departureTime;

    @NotNull
    private List<String> offeredSeatIds;

    @NotNull
    private PricingMode pricingMode;

    @DecimalMin("0.01")
    private BigDecimal pricePerSeat;

    private Map<String, BigDecimal> seatPrices;

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }

    public String getDropLocation() {
        return dropLocation;
    }

    public void setDropLocation(String dropLocation) {
        this.dropLocation = dropLocation;
    }

    public LocalDateTime getDepartureTime() {
        return departureTime;
    }

    public void setDepartureTime(LocalDateTime departureTime) {
        this.departureTime = departureTime;
    }

    public List<String> getOfferedSeatIds() {
        return offeredSeatIds;
    }

    public void setOfferedSeatIds(List<String> offeredSeatIds) {
        this.offeredSeatIds = offeredSeatIds;
    }

    public PricingMode getPricingMode() {
        return pricingMode;
    }

    public void setPricingMode(PricingMode pricingMode) {
        this.pricingMode = pricingMode;
    }

    public BigDecimal getPricePerSeat() {
        return pricePerSeat;
    }

    public void setPricePerSeat(BigDecimal pricePerSeat) {
        this.pricePerSeat = pricePerSeat;
    }

    public Map<String, BigDecimal> getSeatPrices() {
        return seatPrices;
    }

    public void setSeatPrices(Map<String, BigDecimal> seatPrices) {
        this.seatPrices = seatPrices;
    }
}
