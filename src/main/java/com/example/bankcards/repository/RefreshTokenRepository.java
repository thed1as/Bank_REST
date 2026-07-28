package com.example.bankcards.repository;

import com.example.bankcards.entity.RefreshTokens;
import com.example.bankcards.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.util.UUID;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokens, UUID> {

    Optional<RefreshTokens> findByToken(String refreshToken);

    @Modifying
    void deleteByToken(String refreshToken);

    @Modifying
    void deleteByUser(User user);
}
