package com.company.authservice.service.imple;

import com.company.authservice.config.JwtProperties;
import com.company.authservice.dto.dtoResponse.RefreshRotationResult;
import com.company.authservice.entity.RefreshToken;
import com.company.authservice.entity.User;
import com.company.authservice.exception.InvalidRefreshTokenException;
import com.company.authservice.repository.RefreshTokenRepository;
import com.company.authservice.service.RefreshTokenService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProperties jwtProperties;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_SIZE = 32;

    @Override
    public String generateRefreshToken() {
        // Implement the logic to generate a refresh token
        byte[] randomBytes = new byte[TOKEN_SIZE];

        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    @Override
    public String hashToken(String token) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable", ex
            );
        }

    }


    @Override
    @Transactional
    public String createRefreshToken(User user) {

        String rowToken = generateRefreshToken();
        String hashToken = hashToken(rowToken);
        Instant now = Instant.now();
        Instant expiration = now.plus(jwtProperties.refreshTokenExpiration());

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hashToken);
        refreshToken.setExpiresAt(expiration.atZone(java.time.ZoneOffset.UTC).toLocalDateTime());
        refreshToken.setCreatedAt(now.atZone(java.time.ZoneOffset.UTC).toLocalDateTime());

        refreshTokenRepository.save(refreshToken);
        return rowToken;

    }



    @Override
    @Transactional
    public User validateRefreshToken(String rawToken) {
        String tokenHash = hashToken(rawToken);

        RefreshToken refreshToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() ->
                        new InvalidRefreshTokenException(
                                "Invalid refresh token"
                        )
                );

        Instant now = Instant.now();

        if (refreshToken.getRevokedAt() != null) {
            throw new InvalidRefreshTokenException(
                    "Invalid refresh token"
            );
        }

        if (!refreshToken.getExpiresAt().isAfter(now.atZone(java.time.ZoneOffset.UTC).toLocalDateTime())) {
            throw new InvalidRefreshTokenException(
                    "Invalid refresh token"
            );
        }

        User user = refreshToken.getUser();

        if (!"ACTIVE".equals(user.getStatus())) {
            throw new InvalidRefreshTokenException(
                    "Invalid refresh token"
            );
        }

        return user;
    }


    @Override
    @Transactional
    public RefreshRotationResult rotateRefreshToken(String rawToken) {
        // 1. Convert raw token to SHA-256 hash
        String tokenHash = hashToken(rawToken);

        // 2. Find token and lock the database row
        RefreshToken oldToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() ->
                        new InvalidRefreshTokenException(
                                "Invalid refresh token"
                        )
                );

        Instant now = Instant.now();

        // 3. Check if token is already revoked
        if (oldToken.getRevokedAt() != null) {
            throw new InvalidRefreshTokenException(
                    "Invalid refresh token"
            );
        }

        // 4. Check expiration
        if (!oldToken.getExpiresAt().isAfter(now.atZone(java.time.ZoneOffset.UTC).toLocalDateTime())) {
            throw new InvalidRefreshTokenException(
                    "Invalid refresh token"
            );
        }

        // 5. Check user status
        User user = oldToken.getUser();

        if (!"ACTIVE".equals(user.getStatus())) {
            throw new InvalidRefreshTokenException(
                    "Invalid refresh token"
            );
        }
        // 6. Revoke old refresh token
        oldToken.setRevokedAt(now.atZone(java.time.ZoneOffset.UTC).toLocalDateTime());
        refreshTokenRepository.save(oldToken);
        // 7. Generate and save new refresh token
        String newRefreshToken = createRefreshToken(user);

        return new RefreshRotationResult(
                user,
                newRefreshToken
        );
    }



    @Transactional
    public void revokeRefreshToken(String rawToken, UUID authenticatedUserId) {

        String tokenHash = hashToken(rawToken);

        RefreshToken refreshToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException("Invalid refresh token")
                );

        // Ensure this refresh token belongs to the authenticated user
        if (!refreshToken.getUser().getId().equals(authenticatedUserId)) {
            throw new InvalidRefreshTokenException("Invalid refresh token");
        }

        // Already revoked: nothing to do
        if (refreshToken.getRevokedAt() != null) {return;}
        // Revoke refresh token
        refreshToken.setRevokedAt(LocalDateTime.ofInstant(Instant.now(), ZoneOffset.UTC));

        refreshTokenRepository.save(refreshToken);
    }


}
