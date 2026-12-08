package com.riderz.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AmenityRequest {

    @NotBlank(message = "Amenity name is required")
    @Size(max = 50, message = "Amenity name cannot exceed 50 characters")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}