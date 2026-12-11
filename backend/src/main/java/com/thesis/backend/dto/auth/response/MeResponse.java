package com.thesis.backend.dto.auth.response;

import java.util.UUID;

import com.thesis.backend.entity.account.Role;
import com.thesis.backend.shared.controller.UserHeader;

/**
 * "Tôi là ai": GET /api/auth/me  (bản gốc: GET /api/me).
 * Ví dụ JSON: {"userId":"00000000-0000-0000-0000-000000000002","phone":"0900000002",
 *              "displayName":"Mẹ","role":"OWNER","sellerId":2}
 * Giao diện dùng để hiện tên người đang dùng máy và ẩn / hiện menu theo vai trò.
 *
 * Khác bản gốc: userId là UUID; "username" thay bằng "phone" (đăng nhập bằng SĐT – REFACTOR.md R08).
 *
 * @param userId      id tài khoản
 * @param phone       SĐT đăng nhập
 * @param displayName tên hiển thị
 * @param role        vai trò: ADMIN / OWNER / STAFF (JSON ghi TÊN vai trò, không ghi mã bit)
 * @param sellerId    người bán gắn với tài khoản (null với ADMIN)
 */
public record MeResponse(UUID userId, String phone, String displayName, Role role, Long sellerId) {

    /**
     * Tạo từ người đang đăng nhập (UserHeader do middleware/JwtAuthFilter dựng từ CSDL – luôn mới nhất).
     * "static": gọi thẳng qua tên kiểu, ví dụ MeResponse.from(me), không cần tạo đối tượng trước.
     */
    public static MeResponse from(UserHeader me) {
        return new MeResponse(me.accountId(), me.getPhone(), me.getDisplayName(), me.role(), me.getSellerId());
    }
}
