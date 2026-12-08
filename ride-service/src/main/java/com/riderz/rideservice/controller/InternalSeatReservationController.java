package com.riderz.rideservice.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.riderz.rideservice.dto.SeatHoldRequest;
import com.riderz.rideservice.model.Seat;
import com.riderz.rideservice.service.SeatReservationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/internal/rides/{rideId}/seats")
public class InternalSeatReservationController {

    private final SeatReservationService seatReservationService;

    public InternalSeatReservationController(
            SeatReservationService seatReservationService) {
        this.seatReservationService = seatReservationService;
    }

    @PostMapping("/hold")
    public ResponseEntity<Map<String, Seat>> holdSeats(
            @PathVariable String rideId,
            @Valid @RequestBody SeatHoldRequest request) {

        return ResponseEntity.ok(
                seatReservationService.holdSeats(
                        rideId,
                        request.holdId(),
                        request.seatIds()));
    }

    @PostMapping("/confirm")
    public ResponseEntity<Map<String, Seat>> confirmSeats(
            @PathVariable String rideId,
            @Valid @RequestBody SeatHoldRequest request) {

        return ResponseEntity.ok(
                seatReservationService.confirmSeats(
                        rideId,
                        request.holdId(),
                        request.seatIds()));
    }

    @PostMapping("/cancel-booked")
    public ResponseEntity<Map<String, Seat>> cancelBookedSeats(
                @PathVariable String rideId,
                @Valid @RequestBody SeatHoldRequest request) {

        return ResponseEntity.ok(
                seatReservationService.cancelBookedSeats(
                        rideId,
                        request.holdId(),
                        request.seatIds()));
    }

    @PostMapping("/release")
    public ResponseEntity<Map<String, Seat>> releaseSeats(
            @PathVariable String rideId,
            @Valid @RequestBody SeatHoldRequest request) {

        return ResponseEntity.ok(
                seatReservationService.releaseSeats(
                        rideId,
                        request.holdId(),
                        request.seatIds()));
    }
}