package com.thesis.backend.dto.auth.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Dữ liệu đăng nhập. */
@Data
public class AuthLoginRequest {
    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PHONE)
    @JsonProperty("phone")
    private String phone;

    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PASSWORD)
    @JsonProperty("password")
    private String password;
}
