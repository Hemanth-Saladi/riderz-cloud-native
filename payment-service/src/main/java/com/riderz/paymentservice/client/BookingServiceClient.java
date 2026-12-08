package com.riderz.paymentservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.riderz.paymentservice.dto.BookingPaymentDetails;
import com.riderz.paymentservice.dto.BookingPaymentResultRequest;

@Component
public class BookingServiceClient {

    private final RestClient restClient;
    private final String internalSecret;

    public BookingServiceClient(
            @Value("${riderz.services.booking.url}") String bookingServiceUrl,
            @Value("${riderz.internal.payment-secret}") String internalSecret) {

        this.restClient = RestClient.create(bookingServiceUrl);
        this.internalSecret = internalSecret;
    }

    public BookingPaymentDetails getPaymentDetails(
            String bookingId,
            String authorization) {

        return restClient.get()
                .uri("/api/bookings/{bookingId}/payment-details", bookingId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(BookingPaymentDetails.class);
    }

    public void reportPaymentResult(
            String bookingId,
            BookingPaymentResultRequest request) {

        restClient.post()
                .uri("/internal/bookings/{bookingId}/payment-result", bookingId)
                .header("X-Internal-Service-Key", internalSecret)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }
}
