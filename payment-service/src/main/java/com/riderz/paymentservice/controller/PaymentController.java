package com.riderz.paymentservice.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.riderz.paymentservice.client.UserServiceClient;
import com.riderz.paymentservice.dto.CurrentUserResponse;
import com.riderz.paymentservice.dto.PaymentRequest;
import com.riderz.paymentservice.dto.PaymentResponse;
import com.riderz.paymentservice.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final UserServiceClient userServiceClient;

    public PaymentController(
            PaymentService paymentService,
            UserServiceClient userServiceClient) {

        this.paymentService = paymentService;
        this.userServiceClient = userServiceClient;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @Valid @RequestBody PaymentRequest request) {

        CurrentUserResponse user =
                userServiceClient.getCurrentUser(authorization);

        PaymentResponse payment = paymentService.createPayment(
                request,
                authorization,
                user.id());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(payment);
    }

    @GetMapping("/my-payments")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        CurrentUserResponse user =
                userServiceClient.getCurrentUser(authorization);

        return ResponseEntity.ok(
                paymentService.getMyPayments(user.id()));
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPayment(
            @PathVariable String paymentId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        CurrentUserResponse user =
                userServiceClient.getCurrentUser(authorization);

        return ResponseEntity.ok(
                paymentService.getPayment(paymentId, user.id()));
    }
}
