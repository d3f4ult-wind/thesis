package com.thesis.backend.shared.constant;

import java.time.Duration;

public final class CacheKey {
    // mặc định thời gian hết hạn cache là 1 ngày
    public static final Duration DEFAULT_EXPIRATION = Duration.ofDays(1);

    // jwt
    public static final String JWT_REFRESH_TOKEN = "refresh_token";
}
