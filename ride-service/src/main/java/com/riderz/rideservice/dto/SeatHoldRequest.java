package com.riderz.rideservice.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record SeatHoldRequest(
        @NotBlank String holdId,
        @NotEmpty List<@NotBlank String> seatIds
) {
}