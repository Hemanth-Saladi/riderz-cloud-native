package com.riderz.rideservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.rideservice.dto.RiderProfileResponse;
import com.riderz.rideservice.dto.UserDetailsResponse;

@Service
public class UserServiceClient {

    private final RestClient restClient;

    public UserServiceClient(
            @Value("${riderz.user-service.base-url}") String baseUrl) {

        this.restClient = RestClient.create(baseUrl);
    }

    public UserDetailsResponse getCurrentUser(String token) {

        try {
            return restClient.get()
                    .uri("/api/users/me")
                    .header(HttpHeaders.AUTHORIZATION, token)
                    .retrieve()
                    .body(UserDetailsResponse.class);

        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    exception.getStatusCode(),
                    "Unable to authenticate user through User Service");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "User Service is unavailable");
        }
    }

    public RiderProfileResponse getRiderProfile(String token) {

        try {
            return restClient.get()
                    .uri("/api/users/rider-profile")
                    .header(HttpHeaders.AUTHORIZATION, token)
                    .retrieve()
                    .body(RiderProfileResponse.class);

        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    exception.getStatusCode(),
                    "Unable to retrieve rider profile");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "User Service is unavailable");
        }
    }
}
