package com.thesis.backend.dto.auth.request;

import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Tự đổi PIN của mình: POST /api/auth/me/pin  (ADMIN không dùng PIN -> PIN_NOT_ALLOWED)
 * Ví dụ: {"currentPassword":"me123","newPin":"2468"}
 *
 * @param currentPassword mật khẩu hiện tại (PIN chỉ đổi được khi biết mật khẩu)
 * @param newPin          PIN mới: 4–6 chữ số (Limits.PIN_REGEX)
 */
// @Pattern(regexp = ...): giá trị phải khớp biểu thức chính quy; sai thì báo "message".
public record ChangePinRequest(@NotBlank String currentPassword,
                               @NotBlank @Pattern(regexp = Limits.PIN_REGEX, message = Limits.PIN_MESSAGE) String newPin) {
}
