package com.thesis.backend.entity.activity;

/**
 * CÁC VIỆC ĐƯỢC GHI VÀO NHẬT KÝ THAO TÁC (bảng activity_log, thêm 25/12/2026).
 *
 * enum = danh sách hằng số cố định. Mỗi hằng ở đây mang theo 2 thông tin: nhóm và tên tiếng Việt để hiện trên màn hình.
 * Ví dụ: ActivityAction.ORDER_CANCEL.label() -> "Huỷ đơn"
 *
 * Chọn việc nào để ghi? Những việc làm đổi TIỀN, đổi TỒN KHO, hoặc đổi QUYỀN VÀO hệ thống. Không ghi việc "bán hàng" vì
 * đơn hàng đã có sẵn người bán và giờ bán.
 */
public enum ActivityAction {
    // ----- Tiền -----
    PAYMENT_COLLECT(Group.BUSINESS, "Thu thêm tiền"),
    PAYMENT_REDUCE(Group.BUSINESS, "Sửa giảm số đã trả"),
    ORDER_CANCEL(Group.BUSINESS, "Huỷ đơn"),
    PRICE_CHANGE(Group.BUSINESS, "Đổi giá"),
    // ----- Kho -----
    STOCK_RECEIPT(Group.BUSINESS, "Nhập hàng"),
    STOCK_ADJUST(Group.BUSINESS, "Kiểm kê"),
    PRODUCT_HIDE(Group.BUSINESS, "Ngừng kinh doanh"),
    PRODUCT_RESTORE(Group.BUSINESS, "Kinh doanh lại"),
    // ----- Tài khoản và đăng nhập -----
    ACCOUNT_CREATE(Group.ACCOUNT, "Tạo tài khoản"),
    ACCOUNT_UPDATE(Group.ACCOUNT, "Sửa tài khoản"),
    PASSWORD_RESET(Group.ACCOUNT, "Đặt lại mật khẩu"),
    PIN_RESET(Group.ACCOUNT, "Đặt lại PIN"),
    PASSWORD_CHANGE(Group.ACCOUNT, "Tự đổi mật khẩu"),
    PIN_CHANGE(Group.ACCOUNT, "Tự đổi PIN"),
    LOGIN_BLOCKED(Group.ACCOUNT, "Khoá đăng nhập vì sai nhiều lần"),
    PIN_BLOCKED(Group.ACCOUNT, "Khoá đổi người vì sai PIN nhiều lần");

    /**
     * Nhóm việc, dùng để chia quyền xem:
     * BUSINESS (bán hàng, kho) chỉ CHỦ xem được; ACCOUNT (tài khoản, đăng nhập) thì CHỦ và QUẢN TRỊ đều xem được.
     * Lý do: quản trị viên không được xem chuyện buôn bán của cửa hàng (quyết định D15).
     */
    public enum Group {
        BUSINESS, ACCOUNT
    }

    private final Group group;
    private final String label;

    // Constructor của enum: chạy một lần cho mỗi hằng ở trên, nhận đúng 2 giá trị trong ngoặc.
    ActivityAction(Group group, String label) {
        this.group = group;
        this.label = label;
    }

    public Group group() {
        return group;
    }

    /** Tên tiếng Việt hiện trên màn hình. */
    public String label() {
        return label;
    }
}
