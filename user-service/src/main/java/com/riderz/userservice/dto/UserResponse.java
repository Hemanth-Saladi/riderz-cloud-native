package com.riderz.userservice.dto;

import java.time.LocalDateTime;

public class UserResponse {

    private String id;
    private String email;
    private String phone;
    private String username;
    private String gender;
    private LocalDateTime createdAt;

    public UserResponse(String id, String email, String phone,
                        String username, String gender,
                        LocalDateTime createdAt) {
        this.id = id;
        this.email = email;
        this.phone = phone;
        this.username = username;
        this.gender = gender;
        this.createdAt = createdAt;
    }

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
