package com.thesis.backend.service.auth;

import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.auth.request.LoginRequest;
import com.thesis.backend.dto.auth.response.LoginResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Expiration;
import com.thesis.backend.shared.encrypt.Encrypt;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AccountRepository _accountRepository;
    private final JWTService _jwtService;
    private final CacheService _cacheService;

    @Value("${jwt.cookie-secure:false}")
    private boolean _cookieSecure;

    public LoginResponse login(LoginRequest request, HttpServletResponse response) {
        Account account = _accountRepository.findByPhone(request.getPhone())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_ACCOUNT_NOT_FOUND));
        String pwHashed = account.getPwHashed();
        if (pwHashed != null && !pwHashed.isEmpty() && !Encrypt.matches(request.getPassword(), pwHashed))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_ACCOUNT_NOT_FOUND);

        if (pwHashed == null || pwHashed.isEmpty() || !Boolean.TRUE.equals(account.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_DISABLE);
        }

        String accessToken = _jwtService.generateAccessToken(account);
        String refreshToken = UUID.randomUUID().toString();
        Duration refreshTtl = Duration.ofMillis(Expiration.JWT_REFRESH_TOKEN_MS);
        _cacheService.set(CacheKey.JWT_REFRESH_TOKEN + ":" + refreshToken, account.getId(), refreshTtl);

        ResponseCookie refreshCookie = ResponseCookie.from(CacheKey.JWT_REFRESH_TOKEN, refreshToken)
                .httpOnly(true) // JavaScript (XSS) không đọc được cookie này
                .secure(_cookieSecure) // true khi chạy HTTPS ở production
                .path("/auth") // Chỉ tự động gửi cookie khi gọi tới /auth/** (refresh, logout)
                .maxAge(refreshTtl) // Thời gian sống khớp với cache
                .sameSite("Lax") // Chống CSRF cơ bản (hoặc "Strict" nếu cùng domain)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());

        return LoginResponse.builder().accessToken(accessToken).build();
    }
}
