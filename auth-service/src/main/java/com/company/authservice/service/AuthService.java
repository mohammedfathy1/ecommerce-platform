package com.company.authservice.service;

import com.company.authservice.dto.dtoRequest.LoginRequest;
import com.company.authservice.dto.dtoRequest.RefreshRequest;
import com.company.authservice.dto.dtoRequest.RegisterRequest;
import com.company.authservice.dto.dtoResponse.LoginResponse;
import com.company.authservice.dto.dtoResponse.RegisterResponse;

import java.util.UUID;

public interface AuthService {

    RegisterResponse register(RegisterRequest request);
    LoginResponse login(LoginRequest request);
    LoginResponse refresh(RefreshRequest request);
    void logout(String refreshToken, UUID authenticatedUserId);

}
