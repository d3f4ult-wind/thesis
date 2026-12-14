package com.thesis.backend.service.auth;

import java.security.SecureRandom;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.auth.request.AuthActivateRequest;
import com.thesis.backend.dto.auth.request.AuthChangePasswordRequest;
import com.thesis.backend.dto.auth.request.AuthInitRequest;
import com.thesis.backend.dto.auth.request.AuthLoginRequest;
import com.thesis.backend.dto.auth.response.AuthLoginResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.service.zalo.ZaloService;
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
    private final ZaloService _zaloService;

    @Value("${cookie.secure}")
    private boolean _cookieSecure;

    @Value("${cookie.same-site}")
    private String _cookieSameSite;

    private static final SecureRandom _random = new SecureRandom();

    public AuthLoginResponse login(AuthLoginRequest request, HttpServletResponse response) {
        String phone = request.getPhone().trim();
        Account account = _accountRepository.findByPhone(phone)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ErrorMessage.AUTH_ACCOUNT_NOT_FOUND));
        String pwHashed = account.getPwHashed();
        if (pwHashed != null && !pwHashed.isEmpty() && !EncryptService.matches(request.getPassword(), pwHashed))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_ACCOUNT_NOT_FOUND);

        if (pwHashed == null || pwHashed.isEmpty() || !Boolean.TRUE.equals(account.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_DISABLE);
        }

        String accessToken = _jwtService.generateAccessToken(account);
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
        if (account.getPwHashed() == null || account.getPwHashed().isBlank()
                || !Boolean.TRUE.equals(account.getIsActive())) {
            clearCookie(CacheKey.AUTH_REFRESH_TOKEN, response);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_DISABLE);
        }

        String accessToken = _jwtService.generateAccessToken(account);
        issueRefreshToken(account, response);

        return AuthLoginResponse.builder().accessToken(accessToken).build();
    }

    public boolean logout(String refreshToken, HttpServletResponse response) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            _cacheService.delete(CacheKey.AUTH_REFRESH_TOKEN + ":" + refreshToken);
        }
        clearCookie(CacheKey.AUTH_REFRESH_TOKEN, response);
        return true;
    }

    @Transactional
    public boolean changePassword(String accountId, AuthChangePasswordRequest request) {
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

        String pwHashed = account.getPwHashed();
        if (pwHashed == null || pwHashed.isBlank() || !Boolean.TRUE.equals(account.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_DISABLE);
        }

        if (!EncryptService.matches(request.getCurrentPassword(), pwHashed)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_CURRENT_PASSWORD_INVALID);
        }

        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_NEW_PASSWORD_SAME);
        }

        account.setPwHashed(EncryptService.encode(request.getNewPassword()));
        _accountRepository.save(account);

        return true;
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

    public boolean activate(AuthActivateRequest request, HttpServletResponse response) {
        String phone = request.getPhone().trim();
        Account account = _accountRepository.findByPhone(phone)
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.AUTH_ACCOUNT_NOT_FOUND));
        if (account.getPwHashed() != null && !account.getPwHashed().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_ACCOUNT_ACTIVATED);
        String otpCacheKey = CacheKey.AUTH_ACTIVATE_OTP + ":" + phone;
        String inputOtp = request.getOtp();
        String otpCacheValue = _cacheService.get(otpCacheKey);

        if (inputOtp == null || inputOtp.isBlank()) {
            if (otpCacheValue != null && !otpCacheValue.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        ErrorMessage.AUTH_OTP_TO_MANY_REQUESTS);
            }

            String otp = String.format("%06d", _random.nextInt(1_000_000));
            _cacheService.set(otpCacheKey, otp, Expiration.AUTH_ACTIVATE_OTP);
            _zaloService.sendOtp(phone, otp);

            return true;
        }

        if (otpCacheValue == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_NO_OTP);
        }

        if (!otpCacheValue.equals(inputOtp.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_INVALID_OTP);
        }

        _cacheService.delete(otpCacheKey);

        String activateToken = UUID.randomUUID().toString();
        _cacheService.set(CacheKey.AUTH_ACTIVATE_TOKEN + ":" + phone, activateToken, Expiration.AUTH_ACTIVATE_TOKEN);

        String cookieValue = phone + ":" + activateToken;
        ResponseCookie cookie = ResponseCookie.from(CacheKey.AUTH_ACTIVATE_TOKEN, cookieValue)
                .httpOnly(true)
                .secure(_cookieSecure)
                .path("/auth")
                .maxAge(Expiration.AUTH_ACTIVATE_TOKEN)
                .sameSite(_cookieSameSite)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return true;
    }

    @Transactional
    public boolean init(AuthInitRequest request, String activateCookie, HttpServletResponse response) {
        if (activateCookie == null || activateCookie.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_COOKIE_NOT_FOUND);
        }
        String[] parts = activateCookie.split(":", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_COOKIE_INVALID);
        }

        String phone = parts[0];
        String token = parts[1];

        String tokenCacheKey = CacheKey.AUTH_ACTIVATE_TOKEN + ":" + phone;
        String cachedToken = _cacheService.get(tokenCacheKey);
        if (cachedToken == null || !cachedToken.equals(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_COOKIE_INVALID);
        }

        Account account = _accountRepository.findByPhone(phone)
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.AUTH_ACCOUNT_NOT_FOUND));

        if (account.getPwHashed() != null && !account.getPwHashed().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_ACCOUNT_ACTIVATED);
        }

        account.setPwHashed(EncryptService.encode(request.getPassword()));
        account.setIsActive(true);

        _accountRepository.save(account);

        _cacheService.delete(tokenCacheKey);
        clearCookie(CacheKey.AUTH_ACTIVATE_TOKEN, response);

        return true;
    }
}
