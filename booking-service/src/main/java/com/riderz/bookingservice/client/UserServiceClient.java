package com.riderz.bookingservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.bookingservice.dto.CurrentUserResponse;

@Component
public class UserServiceClient {

    private final RestClient restClient;

    public UserServiceClient(
            @Value("${riderz.services.user.url}") String userServiceUrl) {

        this.restClient = RestClient.create(userServiceUrl);
    }

    public CurrentUserResponse getCurrentUser(String authorization) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {

            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "A valid Bearer token is required");
        }

        try {
            CurrentUserResponse user = restClient.get()
                    .uri("/api/users/me")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(new ParameterizedTypeReference<CurrentUserResponse>() {});

            if (user == null || user.id() == null || user.id().isBlank()) {
                throw new ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED,
                        "Unable to identify the authenticated user");
            }

            return user;

        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    exception.getStatusCode(),
                    "User authentication failed");
        }
    }
}
