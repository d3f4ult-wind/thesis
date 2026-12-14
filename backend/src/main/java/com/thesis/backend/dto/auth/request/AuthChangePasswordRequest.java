package com.thesis.backend.dto.auth.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AuthChangePasswordRequest {
    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PASSWORD)
    @JsonProperty("current_password")
    private String currentPassword;

    @NotBlank(message = ErrorMessage.AUTH_EMPTY_NEW_PASSWORD)
    @Size(min = 6, message = ErrorMessage.AUTH_INVALID_PASSWORD_SIZE)
    @JsonProperty("new_password")
    private String newPassword;
}
