package com.thesis.backend.dto.auth.request;

import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data 
public class AuthInitRequest {
    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PASSWORD)
    @Size(min = 6, message = ErrorMessage.AUTH_INVALID_PASSWORD_SIZE)
    private String password;
}
