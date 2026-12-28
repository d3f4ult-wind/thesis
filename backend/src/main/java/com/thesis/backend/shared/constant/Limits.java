package com.thesis.backend.shared.constant;

/**
 * GIỚI HẠN GIÁ TRỊ NHẬP VÀO, dùng chung cho mọi nơi để không chỗ nào một kiểu.
 *
 * Để làm gì: người bán gõ thừa vài số 0 thì máy phải hỏi lại, không lẳng lặng lưu vào sổ.
 *
 * Cú pháp: "static final" = hằng số, thuộc về class chứ không thuộc về một đối tượng nào.
 * Dấu "_" trong 10_000_000_000L chỉ để dễ đọc, Java bỏ qua nó. Chữ L cuối = số kiểu long
 * (kiểu int chỉ chứa tới khoảng 2,1 tỷ, không đủ).
 */
public final class Limits {
    /** Giá bán, giá nhập, giảm giá, tiền khách trả: tối đa 10 tỷ. Quán nhỏ không có món nào hơn số này. */
    public static final long MAX_MONEY = 10_000_000_000L;

    /** Tổng một đơn hay một phiếu nhập: tối đa 1.000 tỷ. Vượt là chắc chắn gõ nhầm. */
    public static final long MAX_DOCUMENT_TOTAL = 1_000_000_000_000L;

    /** Số lượng một dòng hàng, viết dạng chữ vì @DecimalMin và @DecimalMax chỉ nhận chữ. */
    public static final String MIN_QUANTITY = "0.01";
    public static final String MAX_QUANTITY = "1000000";

    /** Số lượng có tối đa 2 số lẻ (2,5 m² gạch), khớp với cột NUMERIC(12, 2) trong database. */
    public static final int QUANTITY_SCALE = 2;
    public static final int QUANTITY_INTEGER_DIGITS = 7;

    /** Một đơn hoặc một phiếu nhập tối đa 200 dòng, chống gửi lên một gói khổng lồ. */
    public static final int MAX_LINES = 200;

    /** SĐT khách, SĐT nhà phân phối: để trống, hoặc tối đa 20 ký tự gồm chữ số, khoảng trắng và + - . ( ) */
    public static final String PHONE_REGEX = "^$|^[0-9+\\-. ()]{3,20}$";

    /** SĐT đăng nhập: đúng 9 tới 11 chữ số, vì nó là tên đăng nhập nên chỉ được có một cách viết. */
    public static final String LOGIN_PHONE_REGEX = "^0[0-9]{8,10}$";

    /** Mã PIN: 4 tới 6 chữ số. */
    public static final String PIN_REGEX = "^[0-9]{4,6}$";

    private Limits() {
    }
}
