package com.thesis.backend.shared.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * TIỆN ÍCH TIỀN TỆ: mọi phép làm tròn tiền trong ứng dụng đều đi qua đây cho thống nhất.
 *
 * Quy ước của dự án: tiền là VND, KHÔNG có phần lẻ, luôn dùng BigDecimal.
 *
 * Tại sao không dùng double?
 *   double lưu số thực theo hệ nhị phân nên tính sai số lẻ: 0.1 + 0.2 = 0.30000000000000004.
 *   Cộng dồn hàng nghìn đơn hàng sẽ lệch tiền. BigDecimal tính chính xác như tính tay.
 */
// "final class": không cho class khác kế thừa (extends) class này – đây chỉ là hộp đựng hàm tiện ích.
public final class Money {

    /**
     * Constructor private: KHÔNG cho tạo đối tượng Money (new Money() sẽ báo lỗi biên dịch),
     * vì mọi hàm ở đây đều static, gọi thẳng Money.round(...).
     */
    private Money() {
    }

    /**
     * Làm tròn về số nguyên đồng, kiểu "làm tròn thông thường" (.5 làm tròn lên).
     *
     * Ví dụ: round(12345.5) = 12346 ; round(12345.4) = 12345
     *   Bán 2,5 m² gạch giá 280.001đ/m² -> 700.002,5 -> làm tròn 700.003đ.
     *
     * @param value số tiền có thể có phần lẻ
     * @return số tiền đã làm tròn, scale = 0 (0 chữ số sau dấu phẩy)
     */
    public static BigDecimal round(BigDecimal value) {
        // setScale(0, HALF_UP): giữ 0 chữ số thập phân, làm tròn "nửa lên".
        return value.setScale(0, RoundingMode.HALF_UP);
    }

    /**
     * "nz" = "null thành zero": nếu giá trị null (frontend không gửi trường đó) thì coi là 0.
     *
     * Ví dụ: nz(null) = 0 ; nz(20000) = 20000
     * Dùng cho các trường không bắt buộc như giảm giá, ngưỡng sắp hết.
     */
    public static BigDecimal nz(BigDecimal value) {
        // Toán tử 3 ngôi: (điều kiện) ? giá_trị_nếu_đúng : giá_trị_nếu_sai
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * Đổi số tiền thành chữ để ghép vào câu thông báo (25/12/2026).
     *
     * Ví dụ: vnd(1500000) = "1.500.000 đ" ; vnd(0) = "0 đ"
     * Tại sao không dùng toPlainString()? Người lớn tuổi đọc "1500000 đ" rất dễ nhầm số 0.
     *
     * @param value số tiền, không null
     */
    public static String vnd(BigDecimal value) {
        // DecimalFormat: đổi số thành chữ theo mẫu. Mẫu "#,##0" = cứ 3 chữ số thì chèn một dấu ngăn cách.
        // Dấu ngăn cách mặc định phụ thuộc ngôn ngữ của MÁY CHỦ (máy tiếng Anh dùng dấu phẩy) -> đặt hẳn là dấu chấm.
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        return new DecimalFormat("#,##0", symbols).format(value) + " đ";
    }
}
