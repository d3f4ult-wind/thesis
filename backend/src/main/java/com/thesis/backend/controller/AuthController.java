package com.thesis.backend.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.auth.request.AuthChangePasswordRequest;
import com.thesis.backend.dto.auth.request.AuthChangePinRequest;
import com.thesis.backend.dto.auth.request.AuthLoginRequest;
import com.thesis.backend.dto.auth.request.AuthSwitchRequest;
import com.thesis.backend.dto.auth.response.AuthLoginResponse;
import com.thesis.backend.dto.auth.response.AuthSwitchableResponse;
import com.thesis.backend.service.auth.AuthService;
import com.thesis.backend.service.auth.JWTService.JWTServiceExtension;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.controller.BaseController;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Địa chỉ API đăng nhập. Chỉ login, refresh và logout là gọi được khi chưa đăng nhập (xem SecurityConfig).
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController extends BaseController {
    private final AuthService _authService;

    @PostMapping("/login")
    public ResponseEntity<AuthLoginResponse> login(
            @Valid @RequestBody AuthLoginRequest request,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.login(request, getClientIp(getCurrentRequest()), response));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthLoginResponse> refresh(
            @CookieValue(name = CacheKey.AUTH_REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.refresh(refreshToken, response));
    }

    @PostMapping("/logout")
    public ResponseEntity<Boolean> logout(
            @CookieValue(name = CacheKey.AUTH_REFRESH_TOKEN, required = false) String refreshToken,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.logout(refreshToken, JWTServiceExtension.extractToken(authHeader),
                response));
    }

    @GetMapping("/switchable")
    public ResponseEntity<List<AuthSwitchableResponse>> getSwitchable() {
        return ResponseEntity.ok(_authService.getSwitchable(getUserHeader()));
    }

    @PostMapping("/switch")
    public ResponseEntity<AuthLoginResponse> switchAccount(
            @Valid @RequestBody AuthSwitchRequest request,
            @CookieValue(name = CacheKey.AUTH_REFRESH_TOKEN, required = false) String refreshToken,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.switchAccount(getUserHeader(), request, refreshToken,
                JWTServiceExtension.extractToken(authHeader), getClientIp(getCurrentRequest()), response));
    }

    @PostMapping("/change-password")
    public ResponseEntity<AuthLoginResponse> changePassword(
            @Valid @RequestBody AuthChangePasswordRequest request,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.changePassword(getUserHeader(), request, response));
    }

    @PostMapping("/change-pin")
    public ResponseEntity<AuthLoginResponse> changePin(
            @Valid @RequestBody AuthChangePinRequest request,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.changePin(getUserHeader(), request, response));
    }
}
