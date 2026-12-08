package com.riderz.paymentservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.riderz.paymentservice.dto.CurrentUserResponse;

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
                    HttpStatus.UNAUTHORIZED,
                    "A valid Bearer token is required");
        }

        CurrentUserResponse user = restClient.get()
                .uri("/api/users/me")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(CurrentUserResponse.class);

        if (user == null || user.id() == null || user.id().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Unable to identify authenticated user");
        }

        return user;
    }
}
