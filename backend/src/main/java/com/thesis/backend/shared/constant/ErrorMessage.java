package com.thesis.backend.shared.constant;

public final class ErrorMessage {
    // auth
    public static final String AUTH_EMPTY_PHONE = "Số điện thoại không được để trống.";
    public static final String AUTH_EMPTY_PASSWORD = "Mật khẩu không được để trống.";
    public static final String AUTH_ACCOUNT_NOT_FOUND = "Số điện thoại hoặc mật khẩu không đúng.";
    public static final String AUTH_DISABLE = "Tài khoản đã bị khóa.";
    public static final String AUTH_INVALID_PASSWORD_SIZE = "Mật khẩu phải có ít nhất 6 ký tự.";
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
    public static final String ACCOUNT_PHONE_EXISTS = "Số điện thoại đã được sử dụng.";
    public static final String ACCOUNT_CANNOT_DELETE_SELF = "Không thể tự xóa tài khoản của chính mình.";
    public static final String ACCOUNT_IN_USE = "Tài khoản đang được sử dụng bởi dữ liệu khác, không thể xóa.";

    // shop
    public static final String SHOP_EMPTY_NAME = "Tên shop không được để trống.";
    public static final String SHOP_INVALID_NAME_SIZE = "Tên shop không được vượt quá 255 ký tự.";
    public static final String SHOP_EMPTY_OWNER = "Chủ shop không được để trống.";
    public static final String SHOP_NOT_FOUND = "Không tìm thấy shop.";
    public static final String SHOP_FORBIDDEN = "Bạn không có quyền chỉnh sửa shop này.";

    // code
    public static final String CODE_INVALID_COUNT = "Số lượng mã phải lớn hơn hoặc bằng 1.";
    public static final String CODE_NOT_ENOUGH = "Không còn đủ mã để cấp.";

    // storage
    public static final String IMAGE_EMPTY = "Ảnh không được để trống.";
    public static final String IMAGE_INVALID_SIZE = "Ảnh không được vượt quá 5MB.";
    public static final String IMAGE_INVALID_TYPE = "Ảnh phải có định dạng JPG, PNG hoặc WEBP.";
    public static final String STORAGE_ERROR = "Không thể xử lý tệp, vui lòng thử lại sau.";

    // filter
    public static final String FILTER_EMPTY_NAME = "Tên trường lọc không được để trống.";
    public static final String FILTER_EMPTY_TYPE = "Kiểu lọc không được để trống.";
    public static final String FILTER_INVALID_FIELD = "Trường lọc không hợp lệ.";
    public static final String FILTER_INVALID_TYPE = "Kiểu lọc không phù hợp với trường dữ liệu.";
    public static final String FILTER_INVALID_VALUE = "Giá trị lọc không hợp lệ.";
    public static final String FILTER_INVALID_DATE_RANGE = "Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.";
    public static final String FILTER_INVALID_SORT = "Trường sắp xếp không hợp lệ.";
    public static final String FILTER_INVALID_CONFIG = "Cấu hình bộ lọc không hợp lệ.";
    public static final String PAGING_INVALID_PAGE_INDEX = "Trang phải lớn hơn hoặc bằng 1.";
    public static final String PAGING_INVALID_PAGE_SIZE = "Số dòng mỗi trang phải từ 1 đến 100.";
}
