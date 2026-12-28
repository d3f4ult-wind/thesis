package com.thesis.backend.shared.constant;

import java.time.Duration;

/** Các vé đăng nhập sống được bao lâu. */
public final class Expiration {
    // auth
    public static final Duration AUTH_ACCESS_TOKEN = Duration.ofMinutes(15);
    public static final Duration AUTH_REFRESH_TOKEN = Duration.ofDays(15);
    /** Dùng đều mỗi ngày thì sau 30 ngày cũng phải gõ lại mật khẩu một lần, phòng khi điện thoại rơi vào tay người khác. */
    public static final Duration AUTH_SESSION_MAX = Duration.ofDays(30);

    private Expiration() {
    }
}
