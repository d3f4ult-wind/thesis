package com.thesis.backend.dto.auth.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/** Tự đổi mã PIN. Phải gõ mật khẩu, để người mượn máy một lúc không đổi PIN của mình được. */
@Data
public class AuthChangePinRequest {
    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PASSWORD)
    @JsonProperty("current_password")
    private String currentPassword;

    @NotNull(message = ErrorMessage.AUTH_PIN_INVALID_FORMAT)
    @Pattern(regexp = Limits.PIN_REGEX, message = ErrorMessage.AUTH_PIN_INVALID_FORMAT)
    @JsonProperty("new_pin")
    private String newPin;
}
