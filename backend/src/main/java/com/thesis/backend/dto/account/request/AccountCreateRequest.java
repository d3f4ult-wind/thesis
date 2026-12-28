package com.thesis.backend.dto.account.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Quản trị viên tạo tài khoản. Người bán phải có mã PIN, quản trị viên thì không được có. */
@Data
public class AccountCreateRequest {
    @NotBlank(message = ErrorMessage.ACCOUNT_EMPTY_NAME)
    @Size(max = 100, message = ErrorMessage.ACCOUNT_INVALID_NAME_SIZE)
    @JsonProperty("name")
    private String name;

    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PHONE)
    @Pattern(regexp = Limits.LOGIN_PHONE_REGEX, message = ErrorMessage.ACCOUNT_INVALID_PHONE)
    @JsonProperty("phone")
    private String phone;

    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PASSWORD)
    @JsonProperty("password")
    private String password;

    @Pattern(regexp = Limits.PIN_REGEX, message = ErrorMessage.AUTH_PIN_INVALID_FORMAT)
    @JsonProperty("pin")
    private String pin;

    @JsonProperty("is_admin")
    private Boolean isAdmin = false;

    @JsonProperty("is_active")
    private Boolean isActive = true;
}
