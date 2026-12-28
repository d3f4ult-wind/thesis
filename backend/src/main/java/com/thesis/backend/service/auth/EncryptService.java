package com.thesis.backend.service.auth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Băm mật khẩu và mã PIN bằng BCrypt.
 *
 * Băm là đổi một chiều: từ mật khẩu ra được chuỗi băm, từ chuỗi băm không quay lại được mật khẩu. Database lộ ra ngoài thì
 * kẻ xấu vẫn không biết mật khẩu. Số 12 là độ chậm: mỗi lần so mất khoảng 0,3 giây, người thường không thấy gì nhưng ai dò
 * hàng triệu mật khẩu thì rất lâu.
 */
public final class EncryptService {
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(12);

    public static String encodeBase64(String input) {
        return Base64.getEncoder().encodeToString(input.getBytes(StandardCharsets.UTF_8));
    }

    public static String encode(String input) {
        return ENCODER.encode(input);
    }

    public static boolean matches(String rawPassword, String encodedPassword) {
        return ENCODER.matches(rawPassword, encodedPassword);
    }
}
