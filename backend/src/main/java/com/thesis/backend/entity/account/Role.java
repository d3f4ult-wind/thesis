package com.thesis.backend.entity.account;

/**
 * VAI TRÒ NGƯỜI DÙNG (quyết định D15 của dự án gốc – design/decisions.md).
 *
 * Quyền của từng vai trò khai báo TẬP TRUNG ở config/SecurityConfig (theo đường dẫn API):
 *   ADMIN – người kỹ thuật (sinh viên): CHỈ quản lý tài khoản + xem nhật ký lỗi (/api/admin/**).
 *           Không bán hàng, không sửa kho, không xem doanh thu trong ứng dụng.
 *   OWNER – chủ cửa hàng (bố, mẹ, chị con gái): mọi nghiệp vụ + báo cáo + huỷ đơn + kiểm kê + sửa danh mục.
 *   STAFF – nhân viên (nếu quán thuê): bán hàng, nhập hàng, xem sản phẩm / kho / đơn.
 *
 * LƯU TRONG CSDL THẾ NÀO? Bộ khung có cột account.role_code là CHUỖI BIT ('^[01]+$').
 * Dự án dùng 3 bit theo thứ tự  ADMIN | OWNER | STAFF  (REFACTOR.md R09):
 *   "100" = ADMIN, "010" = OWNER, "001" = STAFF.  Mỗi tài khoản đúng 1 vai trò (V0003 có CHECK).
 * Ánh xạ chữ <-> bit CHỈ nằm ở enum này (code() và fromCode()) để không rải chuỗi "010" khắp nơi.
 *
 * Spring Security kiểm tra quyền qua "authority" dạng "ROLE_<tên>", ví dụ ROLE_OWNER (xem authority()).
 */
// enum có trường riêng: mỗi hằng (ADMIN, OWNER, STAFF) gọi constructor Role(String code) với mã bit của nó.
public enum Role {
    ADMIN("100"),
    OWNER("010"),
    STAFF("001");

    /** Mã bit lưu ở cột role_code. "final" = gán một lần trong constructor, không đổi được. */
    private final String code;

    // Constructor của enum luôn là private (Java tự hiểu) – chỉ dùng cho 3 hằng ở trên.
    Role(String code) {
        this.code = code;
    }

    /** Mã bit để lưu CSDL / đưa vào JWT, ví dụ OWNER.code() = "010". */
    public String code() {
        return code;
    }

    /** Tên quyền cho Spring Security, ví dụ OWNER.authority() = "ROLE_OWNER". */
    public String authority() {
        return "ROLE_" + name();
    }

    /**
     * Đổi mã bit trong CSDL -> vai trò.
     *
     * Ví dụ: fromCode("010") = OWNER; fromCode("111") = null (không hợp lệ).
     *
     * @param code giá trị cột role_code (có thể null)
     * @return vai trò tương ứng, hoặc null nếu mã không thuộc 3 giá trị đã định
     */
    public static Role fromCode(String code) {
        // values() = mảng mọi hằng của enum: [ADMIN, OWNER, STAFF].
        for (Role r : values()) {
            if (r.code.equals(code)) {
                return r;
            }
        }
        return null;
    }
}
