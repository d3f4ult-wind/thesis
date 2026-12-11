package com.thesis.backend.shared.constant;

import java.time.Duration;

public final class CacheKey {
    // mặc định thời gian hết hạn cache là 1 ngày
    public static final Duration DEFAULT_EXPIRATION = Duration.ofDays(1);

    // jwt
    public static final String JWT_REFRESH_TOKEN = "refresh_token";

    // đổi người bằng PIN (REFACTOR.md R11) – khoá cache = tiền tố + ":" + refresh token (= "phiên trình duyệt",
    // xem Javadoc của service/auth/AuthService), ví dụ "pin_switch_failed:3f2a..."
    public static final String PIN_SWITCH_FAILED = "pin_switch_failed";   // số lần sai liên tiếp
    public static final String PIN_SWITCH_BLOCKED = "pin_switch_blocked"; // đang bị khoá đổi người (có TTL)
}
