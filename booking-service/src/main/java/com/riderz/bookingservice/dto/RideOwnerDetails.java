package com.riderz.bookingservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RideOwnerDetails(
        String id,
        String riderId,
        String status
) {
}
