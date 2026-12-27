package com.thesis.backend.dto.auth.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Tự đổi mật khẩu của mình: POST /api/auth/me/password
 * Ví dụ: {"currentPassword":"me123","newPassword":"matkhaumoi"}
 *
 * @param currentPassword mật khẩu hiện tại (bắt buộc nhập lại để chắc chắn là chính chủ)
 * @param newPassword     mật khẩu mới, ít nhất 8 ký tự (quy tắc đầy đủ: shared/encrypt/SecretRules)
 */
public record ChangePasswordRequest(@NotBlank String currentPassword,
                                    @NotBlank String newPassword) {
}
