package com.riderz.bookingservice.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record CreateBookingRequest(

        @NotBlank
        String rideId,

        @NotEmpty
        List<@NotBlank String> seatIds,

        @NotBlank
        @Size(max = 500)
        String pickupLocation

) {
}
