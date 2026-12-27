package com.thesis.backend.shared.constant;

import java.time.Duration;

public final class CacheKey {
    // mặc định thời gian hết hạn cache là 1 ngày
    public static final Duration DEFAULT_EXPIRATION = Duration.ofDays(1);

    // jwt
    public static final String JWT_REFRESH_TOKEN = "refresh_token";

    // đếm số lần thử sai mật khẩu / PIN (25/12/2026) – dùng trong service/auth/AttemptLimiter
    public static final String ATTEMPT_COUNT = "attempt_count";     // đã sai mấy lần liên tiếp
    public static final String ATTEMPT_LEVEL = "attempt_level";     // đã bị khoá mấy lần trong 24 giờ (khoá lâu dần)
    public static final String ATTEMPT_BLOCKED = "attempt_blocked"; // đang bị khoá (tự hết hạn)
}
