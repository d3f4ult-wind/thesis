package com.thesis.backend.dto.auth.response;

/**
 * Một tài khoản dùng thử của chế độ demo: GET /api/auth/demo-accounts (25/12/2026).
 * Ví dụ: {"displayName":"Mẹ (Chủ)","phone":"0900000002","password":"me123","pin":"2222"}
 *
 * @param pin null với quản trị viên (không dùng PIN)
 */
public record DemoAccount(String displayName, String phone, String password, String pin) {
}
