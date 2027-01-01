package com.thesis.backend.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.auth.request.AuthChangePasswordRequest;
import com.thesis.backend.dto.auth.request.AuthLoginRequest;
import com.thesis.backend.dto.auth.response.AuthLoginResponse;
import com.thesis.backend.service.auth.AuthService;
import com.thesis.backend.service.auth.JWTService.JWTServiceExtension;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.controller.BaseController;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController extends BaseController {
    private final AuthService _authService;

    @PostMapping("/login")
    public ResponseEntity<AuthLoginResponse> login(
            @Valid @RequestBody AuthLoginRequest request,
            @CookieValue(name = CacheKey.AUTH_REFRESH_TOKEN, required = false) String refreshToken,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.login(request, refreshToken,
                JWTServiceExtension.extractToken(authHeader), response));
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

    @PostMapping("/change-password")
    public ResponseEntity<Boolean> changePassword(
            @Valid @RequestBody AuthChangePasswordRequest request,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.changePassword(getUserHeader().getId(), request, response));
    }
}
