package com.riderz.bookingservice.dto;

import java.time.LocalDateTime;

public record CurrentUserResponse(
        String id,
        String email,
        String phone,
        String username,
        String gender,
        LocalDateTime createdAt
) {}
