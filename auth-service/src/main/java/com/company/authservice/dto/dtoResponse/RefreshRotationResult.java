package com.company.authservice.dto.dtoResponse;

import com.company.authservice.entity.User;

public record RefreshRotationResult(

        User user,
        String refreshToken
) {
}
