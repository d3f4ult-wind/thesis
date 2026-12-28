package com.thesis.backend.service.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;

/**
 * LUẬT ĐẶT MẬT KHẨU VÀ MÃ PIN. Áp dụng khi tạo tài khoản, đặt lại và tự đổi, không áp dụng lúc đăng nhập.
 *
 * Mật khẩu chỉ cần từ 8 ký tự và không dễ đoán. Không bắt có chữ hoa hay ký tự đặc biệt: bắt như vậy thì
 * bố mẹ đặt Matkhau@1 rồi dán giấy lên màn hình, còn kém an toàn hơn.
 */
public final class SecretRules {
    private static final int MIN_PASSWORD_LENGTH = 8;
    /** Thuật toán BCrypt chỉ dùng 72 byte đầu. Chữ có dấu tốn 2 đến 3 byte nên phải đếm byte, không đếm chữ. */
    private static final int MAX_PASSWORD_BYTES = 72;

    /** Những mật khẩu bị thử đầu tiên khi có người dò. */
    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "password", "password1", "password123", "passw0rd", "qwertyui", "qwerty123", "qwertyuiop", "iloveyou",
            "abcd1234", "abc12345", "abc123456", "a1234567", "aa123456", "admin123", "admin1234", "administrator",
            "matkhau1", "matkhau123", "matkhaumoi", "matkhau@123", "anhyeuem", "emyeuanh", "yeuemnhieu",
            "12341234", "11223344", "123123123", "123321123", "147258369", "987654321", "123456789a", "66668888",
            "68686868", "79797979", "cuahang123", "banhang123", "vietnam123", "nhanvien123");

    private SecretRules() {
    }

    /**
     * Kiểm tra mật khẩu sắp đặt.
     *
     * Ví dụ: "12345678" bị từ chối, "gachmen trang nha" thì được.
     *
     * @param phone SĐT đăng nhập của tài khoản đó, vì không cho đặt mật khẩu trùng SĐT
     * @throws ResponseStatusException 400 kèm lý do
     */
    public static void checkPassword(String password, String phone) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_INVALID_PASSWORD_SIZE);
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_PASSWORD_TOO_LONG);
        }
        if (phone != null && !phone.isBlank() && password.contains(phone)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_PASSWORD_HAS_PHONE);
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON_PASSWORDS.contains(lower) || isRepeatedOrSequence(lower)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_PASSWORD_WEAK);
        }
    }

    /**
     * Kiểm tra mã PIN sắp đặt (đã đúng dạng 4 đến 6 chữ số nhờ @Pattern ở DTO).
     *
     * @throws ResponseStatusException 400 khi là số lặp (1111) hoặc số liên tiếp (1234, 4321)
     */
    public static void checkPin(String pin) {
        if (isRepeatedOrSequence(pin)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_PIN_WEAK);
        }
    }

    /**
     * Chuỗi có phải toàn một ký tự (1111), hoặc đều đặn lên xuống từng bậc (1234, 87654321, abcdefgh) không?
     *
     * Cách làm: lấy hiệu của hai ký tự đầu, rồi xem mọi cặp đứng cạnh nhau phía sau có cùng hiệu đó không.
     * Hiệu 0 là lặp lại, 1 là tăng dần, -1 là giảm dần.
     */
    private static boolean isRepeatedOrSequence(String value) {
        // Trừ hai ký tự là trừ mã số của chúng: '2' - '1' = 1
        int step = value.charAt(1) - value.charAt(0);
        if (Math.abs(step) > 1) {
            return false;
        }
        for (int i = 2; i < value.length(); i++) {
            if (value.charAt(i) - value.charAt(i - 1) != step) {
                return false;
            }
        }
        return true;
    }
}
