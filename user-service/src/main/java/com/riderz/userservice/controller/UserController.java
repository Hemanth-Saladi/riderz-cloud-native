package com.riderz.userservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.riderz.userservice.dto.RegistrationRequest;
import com.riderz.userservice.dto.RiderProfileRequest;
import com.riderz.userservice.dto.RiderProfileResponse;
import com.riderz.userservice.dto.UserResponse;
import com.riderz.userservice.service.RiderProfileService;
import com.riderz.userservice.service.UserAccountService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserAccountService userAccountService;
    private final RiderProfileService riderProfileService;

    public UserController(UserAccountService userAccountService,
                          RiderProfileService riderProfileService) {
        this.userAccountService = userAccountService;
        this.riderProfileService = riderProfileService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody RegistrationRequest request) {

        UserResponse response = userAccountService.registerUser(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            Authentication authentication) {

        UserResponse response = userAccountService.getCurrentUser(
            authentication.getName()
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/rider-profile")
    public ResponseEntity<RiderProfileResponse> updateRiderProfile(
            Authentication authentication,
            @Valid @RequestBody RiderProfileRequest request) {

        RiderProfileResponse response =
            riderProfileService.updateRiderProfile(
                authentication.getName(), request
            );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/rider-profile")
    public ResponseEntity<RiderProfileResponse> getRiderProfile(
            Authentication authentication) {

        return ResponseEntity.ok(
            riderProfileService.getRiderProfile(
                authentication.getName()
            )
        );
    }
}
