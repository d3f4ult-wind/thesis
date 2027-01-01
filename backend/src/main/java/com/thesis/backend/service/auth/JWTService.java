package com.thesis.backend.service.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Expiration;
import com.thesis.backend.shared.controller.UserHeader;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JWTService {
    @Value("${jwt.secret}")
    private String _jwtSecret;

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String CLAIM_ID = "id";
    private static final String CLAIM_NAME = "name";
    private static final String CLAIM_PHONE = "phone";
    private static final String CLAIM_IS_ADMIN = "isAdmin";
    private static final String CLAIM_IS_ACTIVE = "isActive";

    public String generateAccessToken(Account account) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claim(CLAIM_ID, account.getId().toString())
                .claim(CLAIM_NAME, account.getName())
                .claim(CLAIM_PHONE, account.getPhone())
                .claim(CLAIM_IS_ADMIN, account.getIsAdmin())
                .claim(CLAIM_IS_ACTIVE, account.getIsActive())
                .issuedAt(new Date(now))
                .expiration(new Date(now + Expiration.AUTH_ACCESS_TOKEN.toMillis()))
                .signWith(JWTServiceExtension.getSigningKey(_jwtSecret))
                .compact();
    }

    public UserHeader parseUser(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(JWTServiceExtension.getSigningKey(_jwtSecret))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return UserHeader.builder()
                .id(JWTServiceExtension.getClaim(claims, CLAIM_ID, String.class, ""))
                .phone(JWTServiceExtension.getClaim(claims, CLAIM_PHONE, String.class, ""))
                .isAdmin(Boolean.TRUE.equals(claims.get(CLAIM_IS_ADMIN, Boolean.class)))
                .isActive(Boolean.TRUE.equals(claims.get(CLAIM_IS_ACTIVE, Boolean.class)))
                .build();
    }

    public static class JWTServiceExtension {
        private JWTServiceExtension() {
        }

        public static SecretKey getSigningKey(String jwtSecret) {
            try {
                String base64Secret = EncryptService.encodeBase64(jwtSecret);
                byte[] keyBytes = MessageDigest.getInstance("SHA-256")
                        .digest(base64Secret.getBytes(StandardCharsets.UTF_8));
                return Keys.hmacShaKeyFor(keyBytes);
            } catch (NoSuchAlgorithmException e) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        ErrorMessage.AUTH_SHA256_NOT_AVAILABLE);
            }
        }

        public static String extractToken(String authHeader) {
            return authHeader != null && authHeader.startsWith(BEARER_PREFIX)
                    ? authHeader.substring(BEARER_PREFIX.length()).trim()
                    : null;
        }

        public static <T> T getClaim(Claims claims, String name, Class<T> type, T defaultValue) {
            T value = claims.get(name, type);
            return value != null ? value : defaultValue;
        }
    }
}
