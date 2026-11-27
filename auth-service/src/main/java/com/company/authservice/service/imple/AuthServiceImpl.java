package com.company.authservice.service.imple;

import com.company.authservice.config.JwtProperties;
import com.company.authservice.dto.dtoRequest.LoginRequest;
import com.company.authservice.dto.dtoRequest.RefreshRequest;
import com.company.authservice.dto.dtoRequest.RegisterRequest;
import com.company.authservice.dto.dtoResponse.LoginResponse;
import com.company.authservice.dto.dtoResponse.RefreshRotationResult;
import com.company.authservice.dto.dtoResponse.RegisterResponse;
import com.company.authservice.entity.Role;
import com.company.authservice.entity.User;
import com.company.authservice.exception.EmailAlreadyExistsException;
import com.company.authservice.mapper.UserMapper;
import com.company.authservice.repository.RefreshTokenRepository;
import com.company.authservice.repository.RoleRepository;
import com.company.authservice.repository.UserRepository;
import com.company.authservice.security.JwtService;
import com.company.authservice.service.AuthService;
import com.company.authservice.service.RefreshTokenService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final JwtProperties jwtProperties;
    private final RefreshTokenService refreshTokenService;
    private final RefreshTokenServiceImpl refreshTokenServiceImpl;


    private static final String DEFAULT_ROLE ="CUSTOMER";


    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        log.info("User Registration Process Started ");
        String email = normalizeemail(request.email());
        validateEmail(email);
        Role customerRole = getDefaultRole();
        User user =createUser(request,email,customerRole);
        User savedUser = userRepository.saveAndFlush(user);
        log.info("User registration completed successfully. User ID: {}",
                savedUser.getId());

        return userMapper.toResponse(savedUser);
    }

    private String normalizeemail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private Role getDefaultRole() {
        return roleRepository.findByName(DEFAULT_ROLE)
                .orElseThrow(() ->{ log.error("Default CUSTOMER role is not configured");
                    return new RuntimeException("Default role not found");});
    }

    private User createUser(RegisterRequest request,String email, Role role){

        User user = userMapper.toEntity(request);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.getRoles().add(role);
        return user;
    }

    private void validateEmail(String email) {
        if (userRepository.findByEmail(email).isPresent()) {
            log.warn("Email {} is already registered", email);
            throw new EmailAlreadyExistsException();
        }
    }



    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {
        String email = normalizeemail(request.email());
        log.info("Login Process Started");

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.password()
                )
        );
        User user =userRepository.findByEmail(email)
                .orElseThrow(() ->
                    new BadCredentialsException("Invalid email or password")
                );
        String accessToken = jwtService.generateToken(user);
        String refreshToken =refreshTokenService.createRefreshToken(user);

        return new LoginResponse(
                accessToken,
                refreshToken,
                "Bearar",
                jwtProperties.accessTokenExpiration().toSeconds()
        );
    }

    @Override
    public LoginResponse refresh(RefreshRequest request) {
        log.info("Refresh Token Rotation Started");

        // 1. Rotate the old refresh token
        RefreshRotationResult result =
                refreshTokenService.rotateRefreshToken(
                        request.refreshToken()
                );

        // 2. Get the user
        User user = result.user();

        // 3. Generate a new access token
        String accessToken =
                jwtService.generateToken(user);

        // 4. Get the new refresh token
        String newRefreshToken = result.refreshToken();

        log.info("Refresh Token Rotation Completed");

        // 5. Return both tokens
        return new LoginResponse(
                accessToken,
                newRefreshToken,
                "Bearer",
                jwtProperties.accessTokenExpiration().toSeconds()
        );
    }

    @Override
    @Transactional
    public void logout(String refreshToken, UUID authenticatedUserId) {
        log.info("Logout process started for user: {}", authenticatedUserId);

        refreshTokenServiceImpl.revokeRefreshToken(
                refreshToken,
                authenticatedUserId
        );

        log.info("Logout Process Completed for user: {}", authenticatedUserId);

    }

}
