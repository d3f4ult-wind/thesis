package com.thesis.backend.dto.account.request;

import com.thesis.backend.entity.account.Role;

import jakarta.validation.constraints.Size;

/**
 * ADMIN sửa tài khoản: PUT /api/admin/users/{id}. Trường nào null = giữ nguyên.
 * Ví dụ khoá tài khoản: {"active":false}; đổi tên: {"displayName":"Mẹ (Hoa)"}.
 *
 * @param displayName tên hiển thị mới (đồng bộ sang tên người bán)
 * @param role        vai trò mới – chỉ đổi qua lại OWNER <-> STAFF, không đổi từ / sang ADMIN
 * @param active      true = mở khoá, false = khoá (đồng bộ sang người bán)
 */
public record UpdateAccountRequest(@Size(max = 50) String displayName, Role role, Boolean active) {
}
