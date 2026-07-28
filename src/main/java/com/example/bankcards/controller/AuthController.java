package com.example.bankcards.controller;

import com.example.bankcards.dto.request.LogoutRequest;
import com.example.bankcards.dto.request.RefreshTokenRequest;
import com.example.bankcards.dto.request.RegisterRequest;
import com.example.bankcards.dto.response.JwtResponse;
import com.example.bankcards.entity.RefreshTokens;
import com.example.bankcards.entity.User;
import com.example.bankcards.security.CustomUserDetails;
import com.example.bankcards.security.JwtService;
import com.example.bankcards.security.RefreshTokenService;
import com.example.bankcards.service.AuthService;
import com.example.bankcards.dto.request.LoginRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AuthService authService;
    private final AuthenticationManager authenticationManager;

    @PostMapping("/login")
    public ResponseEntity<JwtResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getEmail(),
                        loginRequest.getPassword()
                )
        );

        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
        UUID userId = user.getUser().getId();
        String role = user.getUser().getRole().toString();

        String accessToken = jwtService.generateAccessToken(userId, role);
        String refreshToken = refreshTokenService.createRefreshToken(userId);

        return ResponseEntity.ok(JwtResponse.create(accessToken, refreshToken, "Bearer"));
    }

    @PostMapping("/register")
    public ResponseEntity<JwtResponse> register(@Valid @RequestBody RegisterRequest req) {
        User user = authService.createUser(req);

        String newAccessToken = jwtService.generateAccessToken(user.getId(), user.getRole().toString());
        String newRefreshToken = refreshTokenService.createRefreshToken(user.getId());

        return ResponseEntity.ok(JwtResponse.create(newAccessToken, newRefreshToken, "Bearer"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest req) {
        refreshTokenService.revokeRefreshToken(req.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<JwtResponse> refresh(@Valid @RequestBody RefreshTokenRequest req) {
        RefreshTokens refreshTokens = refreshTokenService.verifyExpiration(req.getRefreshToken());
        User user = refreshTokens.getUser();
        String newAccessToken = jwtService.generateAccessToken(user.getId(), user.getRole().toString());
        return ResponseEntity.ok().body(JwtResponse.create(newAccessToken, refreshTokens.getToken(), "Bearer"));
    }
}
