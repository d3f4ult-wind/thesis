package com.thesis.backend.shared.encrypt;

import com.thesis.backend.shared.constant.Limits;
import com.thesis.backend.shared.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * QUY TẮC ĐẶT MẬT KHẨU VÀ PIN (25/12/2026). Gọi mỗi khi tạo tài khoản, đặt lại, tự đổi – không áp dụng lúc đăng nhập,
 * nên tài khoản cũ có mật khẩu ngắn vẫn vào được, lần đổi sau mới phải theo quy tắc mới.
 *
 * Mật khẩu:
 *   - Ít nhất 8 ký tự (trước là 6). Không bắt phải có chữ hoa, ký tự đặc biệt: bắt như vậy người lớn tuổi hay ghi ra giấy.
 *   - Không nằm trong danh sách hay bị đoán đầu tiên (12345678, matkhau123…), không trùng số điện thoại của mình.
 *   - Không quá 72 byte: thuật toán BCrypt chỉ nhận tới 72 byte. Chữ có dấu tốn 2–3 byte một chữ, nên phải đếm byte chứ
 *     không đếm chữ. Trước đây cho tới 100 ký tự, đặt mật khẩu dài là app báo lỗi hệ thống.
 * PIN: không nhận số quá dễ đoán (1111, 1234, 4321…).
 */
public final class SecretRules {

    private SecretRules() {
    }

    /** Các mật khẩu bị thử đầu tiên. So sánh không phân biệt hoa thường. Set.of(...): tập cố định, tra rất nhanh. */
    private static final Set<String> COMMON = Set.of(
            "password", "password1", "password123", "passw0rd", "qwertyui", "qwerty123", "qwertyuiop", "iloveyou",
            "abcd1234", "abc12345", "abc123456", "a1234567", "aa123456", "admin123", "admin1234", "administrator",
            "matkhau1", "matkhau123", "matkhaumoi", "matkhau@123", "anhyeuem", "emyeuanh", "yeuemnhieu",
            "12341234", "11223344", "123123123", "123321123", "147258369", "987654321", "123456789a", "66668888",
            "68686868", "79797979", "cuahang123", "banhang123", "vietnam123", "nhanvien123");

    /**
     * Kiểm tra mật khẩu sắp đặt.
     *
     * Ví dụ: requireGoodPassword("12345678", "0900000002") -> lỗi 400 PASSWORD_WEAK
     *        requireGoodPassword("hoa giay truoc nha", "0900000002") -> hợp lệ
     *
     * @param phone SĐT đăng nhập của tài khoản (không cho đặt mật khẩu trùng SĐT)
     * @throws ApiException 400 PASSWORD_WEAK kèm lý do bằng tiếng Việt
     */
    public static void requireGoodPassword(String password, String phone) {
        if (password == null || password.length() < Limits.PASSWORD_MIN) {
            throw weak("Mật khẩu phải có ít nhất " + Limits.PASSWORD_MIN + " ký tự.");
        }
        // getBytes(UTF_8).length: số byte thật khi lưu, "ố" tốn 3 byte còn "o" tốn 1 byte.
        if (password.getBytes(StandardCharsets.UTF_8).length > Limits.PASSWORD_MAX_BYTES) {
            throw weak("Mật khẩu quá dài. Đặt ngắn lại, hoặc bớt chữ có dấu.");
        }
        // toLowerCase(Locale.ROOT): đổi sang chữ thường theo quy tắc chung, không phụ thuộc ngôn ngữ của máy chủ.
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON.contains(lower) || isRepeatedOrSequence(lower)) {
            throw weak("Mật khẩu này quá phổ biến, dễ bị đoán. Thử ghép vài từ, ví dụ tên con vật + tên món ăn + một số.");
        }
        if (phone != null && !phone.isBlank() && password.contains(phone)) {
            throw weak("Mật khẩu không được chứa số điện thoại của bạn.");
        }
    }

    /**
     * Kiểm tra PIN sắp đặt (đã đúng dạng 4–6 chữ số nhờ @Pattern ở DTO).
     *
     * @throws ApiException 400 PIN_WEAK nếu là dãy lặp lại (1111) hoặc dãy liên tiếp (1234, 4321)
     */
    public static void requireGoodPin(String pin) {
        if (isRepeatedOrSequence(pin)) {
            throw ApiException.badRequest("PIN_WEAK", "PIN này quá dễ đoán (kiểu 1111 hoặc 1234). Chọn số khác.");
        }
    }

    /**
     * Chuỗi có phải toàn một ký tự lặp lại (1111, aaaaaaaa) hoặc chạy đều lên / xuống từng bậc (1234, 87654321, abcdefgh) không?
     *
     * Cách làm: lấy hiệu giữa ký tự thứ hai và thứ nhất; mọi cặp đứng cạnh nhau phía sau phải có đúng hiệu đó.
     * Hiệu 0 = lặp lại, hiệu 1 = tăng dần, hiệu −1 = giảm dần.
     */
    private static boolean isRepeatedOrSequence(String s) {
        int step = s.charAt(1) - s.charAt(0);   // trừ hai ký tự = trừ mã số của chúng, ví dụ '2' − '1' = 1
        if (Math.abs(step) > 1) {               // Math.abs = giá trị tuyệt đối
            return false;
        }
        for (int i = 2; i < s.length(); i++) {
            if (s.charAt(i) - s.charAt(i - 1) != step) {
                return false;
            }
        }
        return true;
    }

    private static ApiException weak(String message) {
        return ApiException.badRequest("PASSWORD_WEAK", message);
    }
}
