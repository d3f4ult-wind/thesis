package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Vai trò của một người trong cửa hàng, lưu thành chuỗi 0 và 1 ở shop_account.role_code.
 *
 * "value" là vị trí trong chuỗi: "10" = chủ, "01" = nhân viên, "11" = có cả hai.
 * MANAGE là CHỦ cửa hàng, làm được mọi việc của SALE, nên chủ không cần bật thêm vai trò thứ hai.
 * Quản trị viên hệ thống không nằm ở đây, xem cột account.is_admin.
 */
@Getter
@RequiredArgsConstructor
public enum ERole {
    MANAGE(0, "Chủ cửa hàng"),
    SALE(1, "Nhân viên");

    private final int value;
    private final String comment;
}
