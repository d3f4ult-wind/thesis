package com.thesis.backend.service.auth;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.auth.request.AuthChangePasswordRequest;
import com.thesis.backend.dto.auth.request.AuthLoginRequest;
import com.thesis.backend.dto.auth.response.AuthLoginResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Expiration;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AccountRepository _accountRepository;
    private final JWTService _jwtService;
    private final CacheService _cacheService;

    @Value("${cookie.secure}")
    private boolean _cookieSecure;

    @Value("${cookie.same-site}")
    private String _cookieSameSite;

    public AuthLoginResponse login(AuthLoginRequest request, HttpServletResponse response) {
        String phone = request.getPhone().trim();
        Account account = _accountRepository.findByPhone(phone)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ErrorMessage.AUTH_ACCOUNT_NOT_FOUND));

        if (!EncryptService.matches(request.getPassword(), account.getPwHashed())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_ACCOUNT_NOT_FOUND);
        }

        if (!Boolean.TRUE.equals(account.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_DISABLE);
        }

        String accessToken = issueAccessToken(account);
        issueRefreshToken(account, response);

        return AuthLoginResponse.builder().accessToken(accessToken).build();
    }

    public AuthLoginResponse refresh(String refreshToken, HttpServletResponse response) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_REFRESH_TOKEN_INVALID);
        }

        String cacheKey = CacheKey.AUTH_REFRESH_TOKEN + ":" + refreshToken;
        UUID accountId = _cacheService.get(cacheKey);
        _cacheService.delete(cacheKey);

        if (accountId == null) {
            clearCookie(CacheKey.AUTH_REFRESH_TOKEN, response);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_REFRESH_TOKEN_INVALID);
        }

        Account account = _accountRepository.findById(accountId).orElse(null);
        if (account == null) {
            clearCookie(CacheKey.AUTH_REFRESH_TOKEN, response);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_REFRESH_TOKEN_INVALID);
        }
        if (!Boolean.TRUE.equals(account.getIsActive())) {
            clearCookie(CacheKey.AUTH_REFRESH_TOKEN, response);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_DISABLE);
        }

        String accessToken = issueAccessToken(account);
        issueRefreshToken(account, response);

        return AuthLoginResponse.builder().accessToken(accessToken).build();
    }

    public boolean logout(String refreshToken, String accessToken, HttpServletResponse response) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            _cacheService.delete(CacheKey.AUTH_REFRESH_TOKEN + ":" + refreshToken);
        }
        if (accessToken != null && !accessToken.isBlank()) {
            _cacheService.delete(CacheKey.AUTH_ACCESS_TOKEN + ":" + accessToken);
        }
        clearCookie(CacheKey.AUTH_REFRESH_TOKEN, response);
        return true;
    }

    public boolean changePassword(String accountId, AuthChangePasswordRequest request, HttpServletResponse response) {
        if (accountId == null || accountId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_UNAUTHORIZED);
        }

        UUID id;
        try {
            id = UUID.fromString(accountId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_UNAUTHORIZED);
        }

        Account account = _accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));

        if (!Boolean.TRUE.equals(account.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_DISABLE);
        }

        if (!EncryptService.matches(request.getCurrentPassword(), account.getPwHashed())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_CURRENT_PASSWORD_INVALID);
        }

        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_NEW_PASSWORD_SAME);
        }

        account.setPwHashed(EncryptService.encode(request.getNewPassword()));
        _accountRepository.save(account);

        revokeTokens(id);
        clearCookie(CacheKey.AUTH_REFRESH_TOKEN, response);

        return true;
    }

    public void revokeTokens(UUID accountId) {
        _cacheService.deleteByValue(CacheKey.AUTH_REFRESH_TOKEN + ":", accountId);
        revokeAccessTokens(accountId);
    }

    public void revokeAccessTokens(UUID accountId) {
        _cacheService.deleteByValue(CacheKey.AUTH_ACCESS_TOKEN + ":", accountId);
    }

    private String issueAccessToken(Account account) {
        String accessToken = _jwtService.generateAccessToken(account);
        _cacheService.set(CacheKey.AUTH_ACCESS_TOKEN + ":" + accessToken, account.getId(),
                Expiration.AUTH_ACCESS_TOKEN);
        return accessToken;
    }

    private void issueRefreshToken(Account account, HttpServletResponse response) {
        String refreshToken = UUID.randomUUID().toString();
        _cacheService.set(CacheKey.AUTH_REFRESH_TOKEN + ":" + refreshToken, account.getId(),
                Expiration.AUTH_REFRESH_TOKEN);

        ResponseCookie refreshCookie = ResponseCookie.from(CacheKey.AUTH_REFRESH_TOKEN, refreshToken)
                .httpOnly(true)
                .secure(_cookieSecure)
                .path("/auth")
                .maxAge(Expiration.AUTH_REFRESH_TOKEN)
                .sameSite(_cookieSameSite)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
    }

    private void clearCookie(String name, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(_cookieSecure)
                .path("/auth")
                .maxAge(0)
                .sameSite(_cookieSameSite)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
