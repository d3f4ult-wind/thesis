package com.thesis.backend.dto.account.response;

import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.account.Role;

/**
 * Một tài khoản trong màn hình quản lý của ADMIN (GET /api/admin/users). Bản gốc: UserResponse.
 * Ví dụ JSON: {"id":"00000000-0000-0000-0000-000000000004","phone":"0900000004","displayName":"Nhân viên A",
 *              "role":"STAFF","active":true,"hasPin":true,"sellerId":4}
 * Không bao giờ trả mật khẩu / PIN (kể cả bản đã băm) – chỉ báo "hasPin" có hay chưa.
 *
 * @param id          id tài khoản (UUID)
 * @param phone       SĐT đăng nhập (thay "username" của bản gốc)
 * @param displayName tên hiển thị
 * @param role        vai trò
 * @param active      còn hoạt động không
 * @param hasPin      đã đặt PIN chưa
 * @param sellerId    người bán gắn với tài khoản (null với ADMIN)
 */
public record AccountResponse(UUID id, String phone, String displayName, Role role, boolean active,
                              boolean hasPin, Long sellerId) {

    /** Đổi entity -> DTO. */
    public static AccountResponse from(Account a) {
        return new AccountResponse(a.getId(), a.getPhone(), a.getDisplayName(), a.role(), a.active(),
                a.getPinHashed() != null, a.getSellerId());
    }
}
