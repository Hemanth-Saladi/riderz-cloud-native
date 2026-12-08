package com.riderz.bookingservice.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "bookings")
public class Booking {

    @Id
    private String id;

    @Indexed
    private String passengerId;

    @Indexed
    private String rideId;

    private List<String> seatIds;

    private String pickupLocation;

    @Indexed(unique = true)
    private String holdId;

    private BigDecimal totalFare;

    private String currency;

    private BookingStatus status;

    private PaymentStatus paymentStatus;

    private boolean paymentCancellationNotified;

    private boolean seatReleasePending;

    private BookingPaymentMethod paymentMethod;

    private LocalDateTime createdAt;

    private LocalDateTime holdExpiresAt;

    private LocalDateTime confirmedAt;

    private LocalDateTime completedAt;

    private LocalDateTime cancelledAt;

    private String passengerEmail;
    private String passengerName;

    private boolean confirmationNotificationPublished;
    private boolean rideCancellationNotificationPublished;

    public Booking() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPassengerId() {
        return passengerId;
    }

    public void setPassengerId(String passengerId) {
        this.passengerId = passengerId;
    }

    public String getRideId() {
        return rideId;
    }

    public void setRideId(String rideId) {
        this.rideId = rideId;
    }

    public List<String> getSeatIds() {
        return seatIds;
    }

    public void setSeatIds(List<String> seatIds) {
        this.seatIds = seatIds;
    }

    public String getHoldId() {
        return holdId;
    }

    public void setHoldId(String holdId) {
        this.holdId = holdId;
    }

    public BigDecimal getTotalFare() {
        return totalFare;
    }

    public void setTotalFare(BigDecimal totalFare) {
        this.totalFare = totalFare;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getHoldExpiresAt() {
        return holdExpiresAt;
    }

    public void setHoldExpiresAt(LocalDateTime holdExpiresAt) {
        this.holdExpiresAt = holdExpiresAt;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public boolean isPaymentCancellationNotified() {
        return paymentCancellationNotified;
    }

    public void setPaymentCancellationNotified(
            boolean paymentCancellationNotified) {
        this.paymentCancellationNotified = paymentCancellationNotified;
    }

    public BookingPaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(BookingPaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPassengerEmail() {
        return passengerEmail;
    }

    public void setPassengerEmail(String passengerEmail) {
        this.passengerEmail = passengerEmail;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public void setPassengerName(String passengerName) {
        this.passengerName = passengerName;
    }

    public boolean isConfirmationNotificationPublished() {
        return confirmationNotificationPublished;
    }

    public void setConfirmationNotificationPublished(
            boolean confirmationNotificationPublished) {
        this.confirmationNotificationPublished = confirmationNotificationPublished;
    }

    public boolean isRideCancellationNotificationPublished() {
        return rideCancellationNotificationPublished;
    }

    public void setRideCancellationNotificationPublished(
            boolean rideCancellationNotificationPublished) {
        this.rideCancellationNotificationPublished = rideCancellationNotificationPublished;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }

    public boolean isSeatReleasePending() {
        return seatReleasePending;
    }

    public void setSeatReleasePending(boolean seatReleasePending) {
        this.seatReleasePending = seatReleasePending;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}
