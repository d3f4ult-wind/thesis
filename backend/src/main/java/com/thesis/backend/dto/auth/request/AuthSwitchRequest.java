package com.thesis.backend.dto.auth.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/** Đổi người trên máy chung: bấm tên mình rồi gõ mã PIN. */
@Data
public class AuthSwitchRequest {
    @NotNull(message = ErrorMessage.AUTH_EMPTY_ACCOUNT)
    @JsonProperty("account_id")
    private UUID accountId;

    @NotNull(message = ErrorMessage.AUTH_PIN_INVALID_FORMAT)
    @Pattern(regexp = Limits.PIN_REGEX, message = ErrorMessage.AUTH_PIN_INVALID_FORMAT)
    @JsonProperty("pin")
    private String pin;
}
