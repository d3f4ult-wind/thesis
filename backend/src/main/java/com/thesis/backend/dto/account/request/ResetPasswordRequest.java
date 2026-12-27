package com.thesis.backend.dto.account.request;

import jakarta.validation.constraints.NotBlank;

/**
 * ADMIN đặt lại mật khẩu cho người quên: POST /api/admin/users/{id}/reset-password  {"newPassword":"meo muop 1970"}
 *
 * @param newPassword mật khẩu mới, ít nhất 8 ký tự (quy tắc đầy đủ: shared/encrypt/SecretRules)
 */
public record ResetPasswordRequest(@NotBlank String newPassword) {
}
