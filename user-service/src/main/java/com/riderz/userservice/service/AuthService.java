package com.riderz.userservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.userservice.dto.LoginRequest;
import com.riderz.userservice.dto.LoginResponse;
import com.riderz.userservice.dto.UserResponse;
import com.riderz.userservice.model.User;
import com.riderz.userservice.repository.UserRepository;
import com.riderz.userservice.security.JwtService;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
                ));

        if (!passwordEncoder.matches(
                request.getPassword(), user.getPassword())) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        String token = jwtService.generateToken(user.getEmail());

        UserResponse userResponse = new UserResponse(
            user.getId(),
            user.getEmail(),
            user.getPhone(),
            user.getUsername(),
            user.getGender(),
            user.getCreatedAt()
        );

        return new LoginResponse(
            token,
            jwtService.getExpiration(),
            userResponse
        );
    }
}
