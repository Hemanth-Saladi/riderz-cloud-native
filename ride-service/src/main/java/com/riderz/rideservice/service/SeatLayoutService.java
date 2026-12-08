package com.riderz.rideservice.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.rideservice.model.PricingMode;
import com.riderz.rideservice.model.Seat;
import com.riderz.rideservice.model.SeatStatus;

@Service
public class SeatLayoutService {

    public Map<String, Seat> generateSeats(

            int capacity,
            List<String> offeredSeatIds,
            PricingMode pricingMode,
            BigDecimal pricePerSeat,
            Map<String, BigDecimal> seatPrices) {

        if (pricingMode == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pricing mode is required");
        }

        if (capacity != 5 && capacity != 7) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vehicle capacity must be 5 or 7");
        }

        List<String> passengerSeatIds = capacity == 5
                ? List.of("P1", "P2", "P3", "P4")
                : List.of("P1", "P2", "P3", "P4", "P5", "P6");

        if (offeredSeatIds == null || offeredSeatIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select at least one passenger seat");
        }

        if (offeredSeatIds.stream().distinct().count() != offeredSeatIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate seat selection");
        }

        if (!passengerSeatIds.containsAll(offeredSeatIds)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid passenger seat selection");
        }

        Map<String, Seat> seats = new LinkedHashMap<>();

        seats.put("DRIVER", new Seat("DRIVER", SeatStatus.BLOCKED, null));

        for (String seatId : passengerSeatIds) {

            boolean offered = offeredSeatIds.contains(seatId);
            BigDecimal price = null;

            if (offered) {
                if (pricingMode == PricingMode.COMMON) {
                    price = pricePerSeat;
                } else if (pricingMode == PricingMode.INDIVIDUAL) {
                    price = seatPrices == null ? null : seatPrices.get(seatId);
                }
            }

            seats.put(
                    seatId,
                    new Seat(
                            seatId,
                            offered ? SeatStatus.AVAILABLE : SeatStatus.BLOCKED,
                            price));
        }

        return seats;
    }
}