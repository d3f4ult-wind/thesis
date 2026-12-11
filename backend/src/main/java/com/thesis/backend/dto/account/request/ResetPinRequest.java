package com.thesis.backend.dto.account.request;

import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * ADMIN đặt lại PIN cho người quên: POST /api/admin/users/{id}/reset-pin  {"newPin":"1357"}
 *
 * @param newPin PIN mới, 4–6 chữ số
 */
public record ResetPinRequest(@NotBlank @Pattern(regexp = Limits.PIN_REGEX, message = Limits.PIN_MESSAGE) String newPin) {
}
