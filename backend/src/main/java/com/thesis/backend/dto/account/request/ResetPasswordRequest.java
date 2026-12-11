package com.thesis.backend.dto.account.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * ADMIN đặt lại mật khẩu cho người quên: POST /api/admin/users/{id}/reset-password  {"newPassword":"abc123"}
 *
 * @param newPassword mật khẩu mới, 6–100 ký tự
 */
public record ResetPasswordRequest(@NotBlank @Size(min = 6, max = 100) String newPassword) {
}
