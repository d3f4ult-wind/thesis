package com.thesis.backend.shared.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

/**
 * TÍNH TIỀN, một chỗ duy nhất.
 *
 * Tiền là số nguyên đồng nên dùng kiểu long. Số lượng có phần lẻ nên dùng BigDecimal.
 * Không dùng double: double lưu 0,1 không chính xác, cộng nhiều đơn là lệch vài đồng.
 */
public final class Money {
    private Money() {
    }

    /**
     * Thành tiền của một dòng hàng = đơn giá x số lượng, làm tròn tới đồng.
     *
     * Ví dụ: 180.000 đ/m² x 2,55 m² = 459.000 đ. 333.333 đ x 0,05 = 16.666,65 -> 16.667 đ.
     *
     * Lý do làm tròn HALF_UP (từ 0,5 trở lên thì lên 1): đúng cách người ta làm tròn khi tính tiền,
     * và giống hàm ROUND của PostgreSQL nên database kiểm tra lại vẫn khớp.
     *
     * @throws ResponseStatusException 400 khi thành tiền vượt 1.000 tỷ (chắc chắn gõ nhầm)
     */
    public static long lineTotal(long price, BigDecimal quantity) {
        // BigDecimal.valueOf(price): đổi số long thành BigDecimal thì mới nhân được với số lượng
        BigDecimal total = BigDecimal.valueOf(price)
                .multiply(quantity)
                .setScale(0, RoundingMode.HALF_UP);
        return checkTotal(total);
    }

    /**
     * Kiểm tra tổng tiền chưa vượt giới hạn rồi đổi về long.
     *
     * @throws ResponseStatusException 400 khi vượt 1.000 tỷ
     */
    public static long checkTotal(BigDecimal total) {
        // compareTo trả về số dương nếu total lớn hơn. BigDecimal không so bằng dấu > được
        if (total.compareTo(BigDecimal.valueOf(Limits.MAX_DOCUMENT_TOTAL)) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.MONEY_TOO_LARGE);
        }
        return total.longValueExact();
    }

    /**
     * Viết tiền cho người đọc: 1390000 -> "1.390.000 đ". Dùng trong nhật ký thao tác.
     */
    public static String format(long amount) {
        // %,d chèn dấu phân cách hàng nghìn theo kiểu Mỹ (1,390,000), đổi phẩy thành chấm cho đúng kiểu Việt Nam
        return String.format("%,d", amount).replace(',', '.') + " đ";
    }

    /**
     * Viết số lượng cho người đọc: 2.50 -> "2,5"; 3.00 -> "3".
     */
    public static String formatQuantity(BigDecimal quantity) {
        // stripTrailingZeros bỏ số 0 thừa ở cuối. toPlainString để không ra dạng 1E+3
        return quantity.stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
