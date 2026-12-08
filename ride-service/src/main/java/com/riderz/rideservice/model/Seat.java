package com.riderz.rideservice.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Seat {

    private String seatId;
    private SeatStatus status;
    private BigDecimal price;

    private String holdId;
    private LocalDateTime holdExpiresAt;

    public Seat() {
    }

    public Seat(String seatId, SeatStatus status, BigDecimal price) {
        this.seatId = seatId;
        this.status = status;
        this.price = price;
    }

    public String getSeatId() {
        return seatId;
    }

    public void setSeatId(String seatId) {
        this.seatId = seatId;
    }

    public SeatStatus getStatus() {
        return status;
    }

    public void setStatus(SeatStatus status) {
        this.status = status;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getHoldId() {
        return holdId;
    }

    public void setHoldId(String holdId) {
        this.holdId = holdId;
    }

    public LocalDateTime getHoldExpiresAt() {
        return holdExpiresAt;
    }

    public void setHoldExpiresAt(LocalDateTime holdExpiresAt) {
        this.holdExpiresAt = holdExpiresAt;
    }
}