package com.riderz.userservice.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.riderz.userservice.dto.AmenityRequest;
import com.riderz.userservice.dto.AmenityResponse;
import com.riderz.userservice.service.AmenityService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users/amenities")
public class AmenityController {

    private final AmenityService amenityService;

    public AmenityController(AmenityService amenityService) {
        this.amenityService = amenityService;
    }

    @GetMapping
    public ResponseEntity<List<AmenityResponse>> getAllAmenities() {

        return ResponseEntity.ok(
                amenityService.getAllAmenities());
    }

    @PostMapping
    public ResponseEntity<AmenityResponse> addAmenity(
            @Valid @RequestBody AmenityRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(amenityService.addAmenity(request));
    }
}