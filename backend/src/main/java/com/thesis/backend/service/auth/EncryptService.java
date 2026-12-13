package com.thesis.backend.service.auth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public final class EncryptService {
    private static final BCryptPasswordEncoder _encoder = new BCryptPasswordEncoder(12);

    public static String encodeBase64(String input) {
        return Base64.getEncoder().encodeToString(input.getBytes(StandardCharsets.UTF_8));
    }

    public static String encode(String input) {
        return _encoder.encode(input);
    }

    public static boolean matches(String rawPassword, String encodedPassword) {
        return _encoder.matches(rawPassword, encodedPassword);
    }
}
