package com.thesis.backend.shared.constant;

import java.math.BigDecimal;

/**
 * GIỚI HẠN GIÁ TRỊ NHẬP VÀO (D22) – một chỗ duy nhất, dùng trong annotation của các DTO và trong service.
 *
 * Tại sao cần: cột tiền trong CSDL là DECIMAL(15,0) (tối đa ~999 nghìn tỷ), cột số lượng là DECIMAL(12,2)
 * (2 chữ số lẻ). Không chặn trước thì:
 *   - gõ 0,001 m² -> CSDL tự làm tròn thành 0,00 -> sổ kho lệch với thành tiền;
 *   - gõ số rất lớn -> tràn cột -> lỗi khó hiểu;
 *   - gõ 1.500,5 đ -> tiền lẻ không có thật.
 * Giới hạn đặt rộng hơn nhiều so với thực tế cửa hàng (một món ~vài chục triệu, một đơn ~vài trăm triệu).
 *
 * Các hằng là String vì annotation (@DecimalMax) chỉ nhận hằng số lúc biên dịch.
 */
public final class Limits {

    private Limits() {
    }

    /** Tối đa cho MỘT số tiền nhập vào (giá, giảm giá, tiền trả…): 10 tỷ đồng. */
    public static final String MAX_MONEY = "10000000000";

    /** Tối đa cho MỘT số lượng nhập vào (một dòng hàng, tồn đầu kỳ, số kiểm kê): 1 triệu đơn vị. */
    public static final String MAX_QTY = "1000000";

    /** Tối đa tổng tiền MỘT đơn / MỘT phiếu nhập: 1.000 tỷ (an toàn với cột DECIMAL(15,0)). */
    public static final BigDecimal MAX_DOCUMENT_TOTAL = new BigDecimal("1000000000000");

    /** Tồn kho tuyệt đối tối đa (cột DECIMAL(12,2) chứa được ~10 tỷ). */
    public static final BigDecimal MAX_STOCK = new BigDecimal("1000000000");

    /** Số ngày tối đa cho một lần tra lịch sử đơn (tránh tải quá nhiều dữ liệu một lúc). */
    public static final int MAX_SEARCH_DAYS = 366;

    /** Số điện thoại: chữ số, dấu cách và + - . ( ) – ví dụ "0912 345 678", "+84 912-345-678". */
    public static final String PHONE_REGEX = "^[0-9+().\\s-]*$";
    public static final String PHONE_MESSAGE = "chỉ gồm chữ số, dấu cách và các ký tự + - . ( )";

    /**
     * Mã UUID: 36 ký tự gồm số, chữ a–f và dấu gạch nối, ví dụ "3f2a9c1e-7b1d-4c55-9a0e-1c2d3e4f5a6b" (25/12/2026).
     * "[0-9a-fA-F-]{36}" = đúng 36 ký tự, mỗi ký tự là chữ số, chữ a–f (thường / hoa) hoặc dấu "-".
     */
    public static final String UUID_REGEX = "[0-9a-fA-F-]{36}";
    public static final String UUID_MESSAGE = "không đúng định dạng";

    /** Mật khẩu ngắn nhất (25/12/2026, trước là 6). Các quy tắc còn lại ở shared/encrypt/SecretRules. */
    public static final int PASSWORD_MIN = 8;

    /** BCrypt chỉ nhận tới 72 byte; chữ có dấu tốn 2–3 byte một chữ. */
    public static final int PASSWORD_MAX_BYTES = 72;

    /** PIN đổi người: 4–6 CHỮ SỐ (\d = một chữ số, {4,6} = 4 đến 6 lần). Trước nằm ở AuthDtos.PIN_REGEX. */
    public static final String PIN_REGEX = "\\d{4,6}";

    /** Thông báo khi PIN sai định dạng. */
    public static final String PIN_MESSAGE = "PIN phải gồm 4–6 chữ số";

    /**
     * Số điện thoại dùng để ĐĂNG NHẬP (bộ khung đăng nhập bằng SĐT – REFACTOR.md R08): 9–11 chữ số, không dấu cách.
     * Ví dụ hợp lệ: 0912345678. (Khác PHONE_REGEX ở trên – SĐT khách / NPP cho phép dấu cách, gạch nối.)
     */
    public static final String LOGIN_PHONE_REGEX = "\\d{9,11}";

    /** Thông báo khi SĐT đăng nhập sai định dạng. */
    public static final String LOGIN_PHONE_MESSAGE = "Số điện thoại đăng nhập phải gồm 9–11 chữ số, không có dấu cách";
}
