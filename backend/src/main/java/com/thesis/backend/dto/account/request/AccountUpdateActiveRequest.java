package com.thesis.backend.dto.account.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Quản trị viên khoá (false) hoặc mở khoá (true) một tài khoản. */
@Data
public class AccountUpdateActiveRequest {
    @NotNull(message = ErrorMessage.ACCOUNT_EMPTY_ACTIVE)
    @JsonProperty("is_active")
    private Boolean isActive;
}
