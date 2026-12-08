package com.riderz.bookingservice.dto;

import java.util.List;

public record SeatHoldRequest(
        String holdId,
        List<String> seatIds
) {
}
