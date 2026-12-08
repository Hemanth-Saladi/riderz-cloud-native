package com.riderz.bookingservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RideSeatResponse(
        String seatId,
        String status,
        BigDecimal price,
        String holdId,
        LocalDateTime holdExpiresAt
) {
}
