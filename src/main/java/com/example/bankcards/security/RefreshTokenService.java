package com.example.bankcards.security;

import com.example.bankcards.entity.RefreshTokens;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.RefreshTokenRepository;
import com.example.bankcards.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    @Value("${spring.security.refresh-key-expiration}")
    private Long duration;

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    @Transactional
    public String createRefreshToken(UUID userId) {
        User user = userRepository.getReferenceById(userId);
        refreshTokenRepository.deleteByUser(user);
        String jwtString = jwtService.generateRefreshToken(userId);

        RefreshTokens refreshTokens = RefreshTokens.builder()
                .user(user)
                .token(jwtString)
                .expiryDate(Instant.now().plusMillis(duration))
                .build();

        refreshTokenRepository.save(refreshTokens);
        return jwtString;
    }

    @Transactional
    public void revokeRefreshToken(String token) {
        if(token != null && !token.isBlank()) {
            refreshTokenRepository.deleteByToken(token);
        }
    }

    @Transactional
    public RefreshTokens verifyExpiration(String token) {
        RefreshTokens refreshTokens = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if(refreshTokens.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(refreshTokens);
            throw new IllegalArgumentException("refresh token was expired. Please make a new login request");
        }

        return refreshTokens;
    }
}
