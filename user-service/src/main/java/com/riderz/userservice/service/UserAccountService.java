package com.riderz.userservice.service;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.userservice.dto.RegistrationRequest;
import com.riderz.userservice.dto.UserResponse;
import com.riderz.userservice.model.User;
import com.riderz.userservice.repository.UserRepository;

@Service
public class UserAccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAccountService(UserRepository userRepository,
                              PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse registerUser(RegistrationRequest request) {

        String email = request.getEmail().trim().toLowerCase();
        String phone = request.getPhone().trim();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Email is already registered");
        }

        if (userRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Phone number is already registered");
        }

        User user = new User();

        user.setEmail(email);
        user.setPhone(phone);
        user.setUsername(request.getUsername().trim());
        user.setGender(request.getGender());
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        User savedUser = userRepository.save(user);

        return new UserResponse(
            savedUser.getId(),
            savedUser.getEmail(),
            savedUser.getPhone(),
            savedUser.getUsername(),
            savedUser.getGender(),
            savedUser.getCreatedAt()
        );
    }


    public UserResponse getCurrentUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getPhone(),
                user.getUsername(),
                user.getGender(),
                user.getCreatedAt());
    }

}
