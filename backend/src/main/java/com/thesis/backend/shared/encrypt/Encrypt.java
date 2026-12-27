package com.thesis.backend.shared.encrypt;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * BĂM MẬT KHẨU VÀ PIN bằng BCrypt (bộ khung).
 * Số 12 là độ khó: mỗi lần tính lặp 2 mũ 12 = 4.096 vòng. Tăng 1 thì chậm gấp đôi.
 */
public final class Encrypt {
    private static final BCryptPasswordEncoder _encoder = new BCryptPasswordEncoder(12);

    private Encrypt() {
    }

    /**
     * Băm mật khẩu / PIN trước khi lưu. Mỗi lần gọi ra một chuỗi khác nhau vì có thêm "muối" ngẫu nhiên bên trong,
     * nên hai người đặt trùng mật khẩu thì trong CSDL vẫn là hai chuỗi khác nhau.
     *
     * Ví dụ: encode("2222") -> "$2a$12$Kx..." (60 ký tự). Không có cách tính ngược từ chuỗi này ra "2222".
     *
     * @throws IllegalArgumentException nếu dài quá 72 byte (SecretRules đã kiểm tra trước nên bình thường không gặp)
     */
    public static String encode(String input) {
        return _encoder.encode(input);
    }

    /** So mật khẩu người dùng gõ với chuỗi băm trong CSDL. Mất khoảng 0,3 giây – cố ý chậm để người dò không thử nhanh được. */
    public static boolean matches(String rawPassword, String encodedPassword) {
        return _encoder.matches(rawPassword, encodedPassword);
    }
}
