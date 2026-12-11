package com.thesis.backend.dto.auth.response;

import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.account.Role;

/**
 * Một người có thể đổi sang bằng PIN (GET /api/auth/switchable-users, bản gốc /api/session/users):
 * tài khoản đang hoạt động, không phải ADMIN, đã đặt PIN.
 * Ví dụ JSON: {"userId":"00000000-0000-0000-0000-000000000003","displayName":"Con gái","role":"OWNER"}
 *
 * @param userId      id tài khoản (gửi lại trong SwitchRequest)
 * @param displayName tên hiển thị trên ô chọn người
 * @param role        vai trò
 */
public record SwitchableUser(UUID userId, String displayName, Role role) {

    /** Đổi entity -> DTO (không đưa SĐT / PIN ra ngoài). */
    public static SwitchableUser from(Account a) {
        return new SwitchableUser(a.getId(), a.getDisplayName(), a.role());
    }
}
