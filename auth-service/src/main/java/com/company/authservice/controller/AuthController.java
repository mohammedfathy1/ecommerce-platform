package com.company.authservice.controller;

import com.company.authservice.dto.dtoRequest.LoginRequest;
import com.company.authservice.dto.dtoRequest.RefreshRequest;
import com.company.authservice.dto.dtoRequest.RegisterRequest;
import com.company.authservice.dto.dtoResponse.LoginResponse;
import com.company.authservice.dto.dtoResponse.RegisterResponse;
import com.company.authservice.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @Valid @RequestBody RefreshRequest request) {

        LoginResponse response = authService.refresh(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(
            Authentication authentication) {

        UUID userId = (UUID) authentication.getPrincipal();

        return ResponseEntity.ok(
                Map.of("userId", userId)
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
           @Valid @RequestBody RefreshRequest request,
            Authentication authentication) {

        UUID  userId = (UUID) authentication.getPrincipal();
        authService.logout(
                request.refreshToken(),
                userId
        );
        return ResponseEntity.ok().build();
    }

}
