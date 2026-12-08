package com.riderz.paymentservice.dto;

import java.time.LocalDateTime;

public record CurrentUserResponse(
        String id,
        String email,
        String phone,
        String username,
        String gender,
        LocalDateTime createdAt
) {
}
