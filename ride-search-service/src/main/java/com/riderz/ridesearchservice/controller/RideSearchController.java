package com.riderz.ridesearchservice.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.riderz.ridesearchservice.dto.RideSearchResponse;
import com.riderz.ridesearchservice.service.RideSearchService;

@RestController
@RequestMapping("/api/rides")
public class RideSearchController {

    private final RideSearchService rideSearchService;

    public RideSearchController(
            RideSearchService rideSearchService) {

        this.rideSearchService = rideSearchService;
    }

    @GetMapping("/search")
    public List<RideSearchResponse> searchRides(

            @RequestParam(required = false) String source,

            @RequestParam(required = false) String destination,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(defaultValue = "1")
            int seats,

            @RequestParam(required = false)
            BigDecimal maxFare,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
            LocalTime departureAfter,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
            LocalTime departureBefore) {

        return rideSearchService.searchRides(
                source,
                destination,
                date,
                seats,
                maxFare,
                departureAfter,
                departureBefore
        );
    }
}
