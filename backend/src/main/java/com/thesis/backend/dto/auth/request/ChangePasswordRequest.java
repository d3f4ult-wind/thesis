package com.thesis.backend.dto.auth.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Tự đổi mật khẩu của mình: POST /api/auth/me/password
 * Ví dụ: {"currentPassword":"me123","newPassword":"matkhaumoi"}
 *
 * @param currentPassword mật khẩu hiện tại (bắt buộc nhập lại để chắc chắn là chính chủ)
 * @param newPassword     mật khẩu mới, 6–100 ký tự
 */
public record ChangePasswordRequest(@NotBlank String currentPassword,
                                    @NotBlank @Size(min = 6, max = 100) String newPassword) {
}
