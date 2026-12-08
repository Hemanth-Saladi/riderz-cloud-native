package com.riderz.rideservice.dto;

import java.time.LocalDateTime;

public class UserDetailsResponse {

    private String id;
    private String email;
    private String phone;
    private String username;
    private String gender;
    private LocalDateTime createdAt;

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getUsername() {
        return username;
    }

    public String getGender() {
        return gender;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}