package com.riderz.rideservice.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.riderz.rideservice.dto.CreateRideRequest;
import com.riderz.rideservice.dto.RideResponse;
import com.riderz.rideservice.service.RideService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/rides")
public class RideController {

    private final RideService rideService;

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    @PostMapping
    public ResponseEntity<RideResponse> createRide(
            @Valid @RequestBody CreateRideRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rideService.createRide(request, token));
    }

    @GetMapping("/my-rides")
    public ResponseEntity<List<RideResponse>> getMyRides(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token) {

        return ResponseEntity.ok(rideService.getMyRides(token));
    }

    @GetMapping("/{rideId}")
    public ResponseEntity<RideResponse> getRide(
            @PathVariable String rideId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token) {

        return ResponseEntity.ok(rideService.getRide(rideId, token));
    }

    @PutMapping("/{rideId}")
    public ResponseEntity<RideResponse> updateRide(
            @PathVariable String rideId,
            @Valid @RequestBody CreateRideRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token) {

        return ResponseEntity.ok(
                rideService.updateRide(rideId, request, token));
    }

    @PutMapping("/{rideId}/publish")
    public ResponseEntity<RideResponse> publishRide(
            @PathVariable String rideId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token) {

        return ResponseEntity.ok(
                rideService.publishRide(rideId, token));
    }

    @PutMapping("/{rideId}/cancel")
    public ResponseEntity<RideResponse> cancelRide(
            @PathVariable String rideId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token) {

        return ResponseEntity.ok(
                rideService.cancelRide(rideId, token));
    }

    @PutMapping("/{rideId}/start")
    public ResponseEntity<RideResponse> startRide(
            @PathVariable String rideId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token) {

        return ResponseEntity.ok(
                rideService.startRide(rideId, token));
    }

    @PutMapping("/{rideId}/complete")
    public ResponseEntity<RideResponse> completeRide(
            @PathVariable String rideId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token) {

        return ResponseEntity.ok(
                rideService.completeRide(rideId, token));
    }
}
