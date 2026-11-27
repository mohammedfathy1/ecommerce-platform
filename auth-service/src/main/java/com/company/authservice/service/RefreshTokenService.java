package com.company.authservice.service;

import com.company.authservice.dto.dtoResponse.RefreshRotationResult;
import com.company.authservice.entity.User;

public interface RefreshTokenService {
    String generateRefreshToken();
    String hashToken(String token);
    String createRefreshToken(User user);
    User validateRefreshToken(String rawToken);
    RefreshRotationResult rotateRefreshToken(String rawToken);
}
