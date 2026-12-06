package com.thesis.backend.service.auth;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.shared.constant.Expiration;
import com.thesis.backend.shared.encrypt.Encrypt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JWTService {
    @Value("${jwt.secret}")
    private String jwtSecret;

    /**
     * @dev lấy key để encode/decode jwt
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(Encrypt.encodeBase64(jwtSecret));
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * @dev sinh access token
     */
    public String generateAccessToken(Account account) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claim("id", account.getId().toString())
                .claim("phone", account.getPhone())
                .claim("roleCode", account.getRoleCode())
                .claim("isActive", account.getIsActive())
                .issuedAt(new Date(now))
                .expiration(new Date(now + Expiration.JWT_ACCESS_TOKEN_MS))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * @dev giải mã jwt
     */
    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
