package com.thesis.backend.dto.auth.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Tự đổi mật khẩu. Độ dài và độ khó của mật khẩu mới được kiểm tra ở SecretRules. */
@Data
public class AuthChangePasswordRequest {
    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PASSWORD)
    @JsonProperty("current_password")
    private String currentPassword;

    @NotBlank(message = ErrorMessage.AUTH_EMPTY_NEW_PASSWORD)
    @JsonProperty("new_password")
    private String newPassword;
}
