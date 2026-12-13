package com.thesis.backend.shared.constant;

import java.time.Duration;

public final class CacheKey {
    // mặc định thời gian hết hạn cache là 1 ngày
    public static final Duration DEFAULT_EXPIRATION = Duration.ofDays(1);

    // auth
    public static final String AUTH_REFRESH_TOKEN = "auth_refresh_token";
    public static final String AUTH_ACTIVATE_OTP = "auth_activate_otp";
    public static final String AUTH_ACTIVATE_TOKEN = "auth_activate_token";
}
