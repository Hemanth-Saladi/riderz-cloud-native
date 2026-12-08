package com.riderz.bookingservice.client;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.riderz.bookingservice.dto.RideOwnerDetails;
import com.riderz.bookingservice.dto.RideSeatResponse;
import com.riderz.bookingservice.dto.SeatHoldRequest;

@Component
public class RideServiceClient {

    private final RestClient restClient;

    public RideServiceClient(
            @Value("${riderz.services.ride.url}") String rideServiceUrl) {

        this.restClient = RestClient.create(rideServiceUrl);
    }

    public Map<String, RideSeatResponse> holdSeats(
            String rideId,
            String holdId,
            List<String> seatIds) {

        return post(
                rideId,
                "hold",
                new SeatHoldRequest(holdId, seatIds));
    }

    public Map<String, RideSeatResponse> confirmSeats(
            String rideId,
            String holdId,
            List<String> seatIds) {

        return post(
                rideId,
                "confirm",
                new SeatHoldRequest(holdId, seatIds));
    }

    public Map<String, RideSeatResponse> releaseSeats(
            String rideId,
            String holdId,
            List<String> seatIds) {

        return post(
                rideId,
                "release",
                new SeatHoldRequest(holdId, seatIds));
    }

    public Map<String, RideSeatResponse> cancelBookedSeats(
            String rideId,
            String holdId,
            List<String> seatIds) {

        return post(
                rideId,
                "cancel-booked",
                new SeatHoldRequest(holdId, seatIds));
    }

    public RideOwnerDetails getRideForOwner(
            String rideId,
            String authorization) {

        return restClient.get()
                .uri("/api/rides/{rideId}", rideId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(RideOwnerDetails.class);
    }

    private Map<String, RideSeatResponse> post(
            String rideId,
            String operation,
            SeatHoldRequest request) {

        Map<String, RideSeatResponse> response = restClient.post()
                .uri(
                        "/internal/rides/{rideId}/seats/{operation}",
                        rideId,
                        operation)
                .body(request)
                .retrieve()
                .body(new ParameterizedTypeReference<
                        Map<String, RideSeatResponse>>() {
                });

        if (response == null) {
            throw new IllegalStateException(
                    "Ride Service returned an empty seat response");
        }

        return response;
    }
}
