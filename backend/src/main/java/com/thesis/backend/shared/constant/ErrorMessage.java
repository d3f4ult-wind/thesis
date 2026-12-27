package com.thesis.backend.shared.constant;

public final class ErrorMessage {
    // auth
    public static final String AUTH_EMPTY_PHONE = "Số điện thoại không được để trống.";
    public static final String AUTH_EMPTY_PASSWORD = "Mật khẩu không được để trống.";
    public static final String AUTH_ACCOUNT_NOT_FOUND = "Số điện thoại hoặc mật khẩu không đúng.";
    public static final String AUTH_DISABLE = "Tài khoản đã bị khóa hoặc chưa kích hoạt.";

    // ===== Thêm khi refactor (REFACTOR.md R08, R10, R11, R13) =====
    // auth – phiên đăng nhập JWT
    public static final String AUTH_UNAUTHORIZED = "Bạn chưa đăng nhập hoặc phiên đăng nhập đã hết hạn.";
    public static final String AUTH_FORBIDDEN = "Bạn không có quyền thực hiện chức năng này.";
    public static final String AUTH_REFRESH_INVALID = "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.";
    public static final String AUTH_ACCOUNT_DISABLED_NOW = "Tài khoản của bạn vừa bị khoá. Vui lòng liên hệ quản trị viên.";
    // auth – đổi người bằng PIN (D15)
    public static final String PIN_INVALID = "PIN không đúng";
    // %s được thay bằng thời gian còn phải chờ, ví dụ "5 phút" (service/auth/AttemptLimiter)
    public static final String PIN_BLOCKED = "Người này đang bị khoá đổi bằng PIN vì nhập sai quá nhiều lần. "
            + "Thử lại sau %s, hoặc đăng xuất rồi đăng nhập bằng mật khẩu.";
    public static final String AUTH_LOGIN_BLOCKED = "Đăng nhập sai quá nhiều lần. Thử lại sau %s.";
    public static final String PASSWORD_CHECK_BLOCKED = "Nhập sai mật khẩu hiện tại quá nhiều lần. Thử lại sau %s.";
    // account – quản lý tài khoản
    public static final String ACCOUNT_PHONE_TAKEN = "Số điện thoại \"%s\" đã có người dùng";
    public static final String ACCOUNT_PIN_REQUIRED = "Chủ cửa hàng / nhân viên phải có PIN để đổi người trên máy chung";
    public static final String ACCOUNT_PIN_NOT_ALLOWED = "Tài khoản ADMIN không dùng PIN";
    public static final String ACCOUNT_ROLE_CHANGE_NOT_ALLOWED = "Không đổi vai trò từ / sang ADMIN được. Hãy tạo tài khoản mới.";
    public static final String ACCOUNT_CANNOT_DEACTIVATE_SELF = "Không thể tự khoá tài khoản của mình";
    public static final String ACCOUNT_LAST_ADMIN = "Không thể khoá ADMIN cuối cùng";
    public static final String ACCOUNT_WRONG_PASSWORD = "Mật khẩu hiện tại không đúng";
    // chung
    public static final String INTERNAL_ERROR = "Đã xảy ra lỗi hệ thống (mã %s). Lỗi đã được ghi lại cho quản trị viên. "
            + "Vui lòng thử lại; nếu vẫn lỗi, báo mã này cho quản trị viên.";
}
