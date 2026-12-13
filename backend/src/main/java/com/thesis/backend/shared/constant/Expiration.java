package com.thesis.backend.shared.constant;

import java.time.Duration;

public final class Expiration {
    // auth
    public static final Duration AUTH_ACCESS_TOKEN = Duration.ofMinutes(15);
    public static final Duration AUTH_REFRESH_TOKEN = Duration.ofDays(15);
    public static final Duration AUTH_ACTIVATE_OTP = Duration.ofMinutes(5);
    public static final Duration AUTH_ACTIVATE_TOKEN = Duration.ofMinutes(10);
}
