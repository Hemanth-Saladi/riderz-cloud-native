package com.riderz.notificationservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationIdentityClient {

    private final RestClient restClient;

    public NotificationIdentityClient(
            @Value("${riderz.user-service-url:http://localhost:8081}")
            String userServiceUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(userServiceUrl)
                .build();
    }

    public String getAuthenticatedUserId(String authorization) {

        if (authorization == null ||
                !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        try {
            UserIdentity user = restClient.get()
                    .uri("/api/users/me")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            authorization
                    )
                    .retrieve()
                    .body(UserIdentity.class);

            if (user == null || user.id() == null ||
                    user.id().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid user identity"
                );
            }

            return user.id();

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().value() == 401 ||
                    exception.getStatusCode().value() == 403) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid or expired session"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to validate user session"
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "User Service is unavailable"
            );
        }
    }

    private record UserIdentity(String id) {}
}
