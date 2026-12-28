package com.thesis.backend.shared.constant;

import java.time.Duration;

/** Phần đầu của các khoá trong Redis, đặt chung một chỗ để không có hai chức năng dùng trùng khoá. */
public final class CacheKey {
    // mặc định thời gian hết hạn cache là 1 ngày
    public static final Duration DEFAULT_EXPIRATION = Duration.ofDays(1);

    // auth
    public static final String AUTH_REFRESH_TOKEN = "auth_refresh_token";
    public static final String AUTH_ACCESS_TOKEN = "auth_access_token";

    // đếm số lần gõ sai mật khẩu, mã PIN (xem AttemptLimiter)
    public static final String ATTEMPT_COUNT = "attempt_count";
    public static final String ATTEMPT_LEVEL = "attempt_level";
    public static final String ATTEMPT_BLOCKED = "attempt_blocked";

    // danh sách sản phẩm từ Excel đã lưu, để bấm Lưu hai lần không ra sản phẩm trùng
    public static final String EXCEL_IMPORT = "excel_import";

    private CacheKey() {
    }
}
