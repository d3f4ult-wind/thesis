package com.thesis.backend.shared.constant;

public final class ErrorMessage {
    // auth
    public static final String AUTH_EMPTY_PHONE = "Số điện thoại không được để trống.";
    public static final String AUTH_EMPTY_PASSWORD = "Mật khẩu không được để trống.";
    public static final String AUTH_ACCOUNT_NOT_FOUND = "Số điện thoại hoặc mật khẩu không đúng.";
    public static final String AUTH_DISABLE = "Tài khoản đã bị khóa hoặc chưa kích hoạt.";
    public static final String AUTH_INVALID_PASSWORD_SIZE = "Mật khẩu phải có ít nhất 6 ký tự.";
    public static final String AUTH_ACCOUNT_ACTIVATED = "Tài khoản đã được kích hoạt.";
    public static final String AUTH_OTP_TO_MANY_REQUESTS = "Mã OTP đã được gửi trước đó, vui lòng kiểm tra tin nhắn hoặc thử lại sau.";
    public static final String AUTH_NO_OTP = "Mã OTP đã hết hạn hoặc chưa được yêu cầu.";
    public static final String AUTH_INVALID_OTP = "Mã OTP không chính xác.";
    public static final String AUTH_COOKIE_NOT_FOUND = "Thiếu phiên xác thực kích hoạt tài khoản.";
    public static final String AUTH_COOKIE_INVALID = "Phiên kích hoạt không hợp lệ.";
    public static final String AUTH_REFRESH_TOKEN_INVALID = "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.";
    public static final String AUTH_SHA256_NOT_AVAILABLE = "SHA-256 không khả dụng.";
    public static final String AUTH_UNAUTHORIZED = "Bạn chưa đăng nhập hoặc phiên đăng nhập đã hết hạn.";
    public static final String AUTH_EMPTY_NEW_PASSWORD = "Mật khẩu mới không được để trống.";
    public static final String AUTH_CURRENT_PASSWORD_INVALID = "Mật khẩu hiện tại không đúng.";
    public static final String AUTH_NEW_PASSWORD_SAME = "Mật khẩu mới phải khác mật khẩu hiện tại.";

    // account
    public static final String ACCOUNT_ROLE_INVALID = "Role không hợp lệ.";
    public static final String ACCOUNT_NOT_FOUND = "Không tìm thấy tài khoản.";
    public static final String ACCOUNT_FORBIDDEN = "Bạn không có quyền thực hiện thao tác này.";
    public static final String ACCOUNT_CANNOT_UPDATE_SELF = "Không thể tự thay đổi thông tin tài khoản của chính mình.";
    public static final String ACCOUNT_EMPTY_ACTIVE = "Trạng thái kích hoạt không được để trống.";
    public static final String ACCOUNT_EMPTY_ROLE = "Role không được để trống.";
}
