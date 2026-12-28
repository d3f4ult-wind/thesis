package com.thesis.backend.shared.constant;

/** Tên việc ghi trong nhật ký thao tác, đọc lên phải hiểu ngay ai đã làm gì. */
public final class ActionMessage {
    public static final String CREATE = "Tạo mới";
    public static final String UPDATE = "Sửa đổi";
    public static final String DELETE = "Xóa";
    public static final String DEACTIVATE = "Ngừng";
    public static final String ACTIVATE = "Mở lại";

    // sản phẩm
    public static final String PRICE_CHANGE = "Đổi giá";

    // kho
    public static final String STOCK_RECEIPT = "Nhập hàng";
    public static final String STOCK_ADJUST = "Kiểm kê";
    public static final String STOCK_DEFAULT_ADJUST_NOTE = "Kiểm kê";
    public static final String STOCK_INITIAL_NOTE = "Tồn ban đầu";

    // đơn hàng
    public static final String SALE_ORDER_PAYMENT = "Thu nợ";
    public static final String SALE_ORDER_PAYMENT_DECREASE = "Sửa giảm tiền đã trả";
    public static final String SALE_ORDER_CANCEL = "Hủy đơn";
    public static final String SALE_ORDER_STOCK_NOTE = "Đơn hàng ";
    public static final String SALE_ORDER_CANCEL_NOTE = "Hủy đơn ";

    // tài khoản
    public static final String ACCOUNT_CREATE = "Tạo tài khoản";
    public static final String ACCOUNT_UPDATE = "Sửa tài khoản";
    public static final String ACCOUNT_LOCK = "Khóa tài khoản";
    public static final String ACCOUNT_UNLOCK = "Mở khóa tài khoản";
    public static final String ACCOUNT_DELETE = "Xóa tài khoản";
    public static final String ACCOUNT_RESET_PASSWORD = "Đặt lại mật khẩu";
    public static final String ACCOUNT_RESET_PIN = "Đặt lại mã PIN";
    public static final String ACCOUNT_CHANGE_PASSWORD = "Tự đổi mật khẩu";
    public static final String ACCOUNT_CHANGE_PIN = "Tự đổi mã PIN";
    public static final String ACCOUNT_LOGIN_BLOCKED = "Bị chặn vì gõ sai mật khẩu nhiều lần";
    public static final String ACCOUNT_PIN_BLOCKED = "Bị chặn vì gõ sai mã PIN nhiều lần";
    public static final String SHOP_CREATE = "Tạo cửa hàng";
    public static final String SHOP_DELETE = "Xóa cửa hàng";
    public static final String SHOP_ACCOUNT_ADD = "Thêm người vào cửa hàng";
    public static final String SHOP_ACCOUNT_UPDATE = "Đổi vai trò";
    public static final String SHOP_ACCOUNT_REMOVE = "Bỏ người khỏi cửa hàng";

    private ActionMessage() {
    }
}
