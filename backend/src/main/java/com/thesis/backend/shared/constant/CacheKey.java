package com.thesis.backend.shared.constant;

import java.time.Duration;

public final class CacheKey {
    // mặc định thời gian hết hạn cache là 1 ngày
    public static final Duration DEFAULT_EXPIRATION = Duration.ofDays(1);

    // auth
    public static final String AUTH_REFRESH_TOKEN = "auth_refresh_token";
    public static final String AUTH_ACCESS_TOKEN = "auth_access_token";

    // ai
    public static final String GEMINI_API_KEY = "gemini_api_key";
    public static final String GEMINI_MODEL = "gemini_model";
}
