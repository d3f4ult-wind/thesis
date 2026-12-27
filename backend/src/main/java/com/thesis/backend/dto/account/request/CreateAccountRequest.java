package com.thesis.backend.dto.account.request;

import com.thesis.backend.entity.account.Role;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * ADMIN tạo tài khoản: POST /api/admin/users  (bản gốc: CreateUserRequest trong AuthDtos).
 * Ví dụ: {"phone":"0900000005","displayName":"Nhân viên B","role":"STAFF","password":"nhanvienb","pin":"5555"}
 *
 * Khác bản gốc: "username" (chữ thường không dấu) thay bằng "phone" (9–11 chữ số) – REFACTOR.md R08.
 * Quy tắc nghiệp vụ giữ nguyên (xem service/account/AccountService.createAccount):
 *   OWNER / STAFF bắt buộc có PIN và được tự tạo người bán cùng tên; ADMIN không có PIN, không bán hàng.
 *
 * @param phone       SĐT đăng nhập, không trùng tài khoản khác
 * @param displayName tên hiển thị (≤ 50 ký tự), cũng là tên người bán
 * @param role        ADMIN / OWNER / STAFF
 * @param password    mật khẩu, ít nhất 8 ký tự (quy tắc đầy đủ: shared/encrypt/SecretRules)
 * @param pin         PIN 4–6 số (bắt buộc với OWNER / STAFF, bỏ trống với ADMIN)
 */
public record CreateAccountRequest(
        @NotBlank @Pattern(regexp = Limits.LOGIN_PHONE_REGEX, message = Limits.LOGIN_PHONE_MESSAGE) String phone,
        @NotBlank @Size(max = 50) String displayName,
        @NotNull Role role,
        @NotBlank String password,
        @Pattern(regexp = Limits.PIN_REGEX, message = Limits.PIN_MESSAGE) String pin) {
}
