package com.example.bankcards.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

    @Value("${spring.security.secret-access-key}")
    private String SECRET_ACCESS_KEY;
    @Value("${spring.security.secret-refresh-key}")
    private String SECRET_REFRESH_TOKEN;

    @Value("${spring.security.access-key-expiration}")
    private long ACCESS_EXPIRATION_TIME;

    @Value("${spring.security.refresh-key-expiration}")
    private long REFRESH_EXPIRATION_TIME;

    private Key getAccessSignKey() {
        return Keys.hmacShaKeyFor(SECRET_ACCESS_KEY.getBytes());
    }

    private Key getRefreshSignKey() {
        return Keys.hmacShaKeyFor(SECRET_REFRESH_TOKEN.getBytes());
    }

    public String generateAccessToken(UUID userId, String role) {
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("role", role)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_EXPIRATION_TIME))
                .signWith(getAccessSignKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateRefreshToken(UUID userId) {
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + REFRESH_EXPIRATION_TIME))
                .signWith(getRefreshSignKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean validateRefreshToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(getRefreshSignKey())
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public UUID extractUserIdFromRefreshToken(String token) {
        String subject = Jwts.parserBuilder()
                .setSigningKey(getRefreshSignKey())
                .build().parseClaimsJws(token)
                .getBody().getSubject();
        return UUID.fromString(subject);
    }

    public UUID extractUserId(Claims claims) {
        String subject = claims.getSubject();
        if(subject == null || "null".equals(subject)) {
            throw new IllegalStateException("subject is null");
        }
        return UUID.fromString(subject);
    }

    public String extractRole(Claims claims) {
        return claims.get("role", String.class);
    }

    public boolean isTokenExpired(Claims claims) {
        return claims.getExpiration().before(new Date());
    }

    public Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getAccessSignKey())
                .build().parseClaimsJws(token).getBody();
    }

}
