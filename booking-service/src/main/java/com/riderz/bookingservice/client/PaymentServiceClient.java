package com.riderz.bookingservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentServiceClient {

    private final RestClient restClient;
    private final String internalSecret;

    public PaymentServiceClient(
            @Value("${riderz.services.payment.url}") String paymentServiceUrl,
            @Value("${riderz.internal.payment-secret}") String internalSecret) {

        this.restClient = RestClient.create(paymentServiceUrl);
        this.internalSecret = internalSecret;
    }

    public void confirmPaymentReceived(String bookingId) {

        restClient.post()
                .uri("/internal/payments/bookings/{bookingId}/received", bookingId)
                .header("X-Internal-Service-Key", internalSecret)
                .retrieve()
                .toBodilessEntity();
    }
}