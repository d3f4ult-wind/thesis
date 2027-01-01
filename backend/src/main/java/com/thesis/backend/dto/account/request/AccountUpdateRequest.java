package com.thesis.backend.dto.account.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AccountUpdateRequest {
    @NotBlank(message = ErrorMessage.ACCOUNT_EMPTY_NAME)
    @Size(max = 255, message = ErrorMessage.ACCOUNT_INVALID_NAME_SIZE)
    @JsonProperty("name")
    private String name;

    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PHONE)
    @JsonProperty("phone")
    private String phone;

    @Size(min = 6, message = ErrorMessage.AUTH_INVALID_PASSWORD_SIZE)
    @JsonProperty("password")
    private String password;

    @NotNull(message = ErrorMessage.ACCOUNT_EMPTY_ADMIN)
    @JsonProperty("is_admin")
    private Boolean isAdmin;
}
