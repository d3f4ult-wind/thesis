package com.thesis.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.auth.request.LoginRequest;
import com.thesis.backend.dto.auth.response.LoginResponse;
import com.thesis.backend.service.auth.AuthService;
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
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response) {
        return ResponseEntity.ok(_authService.login(request, response));
    }
}
