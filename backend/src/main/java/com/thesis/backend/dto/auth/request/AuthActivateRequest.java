package com.thesis.backend.dto.auth.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data 
public class AuthActivateRequest {
    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PHONE)
    @JsonProperty("phone")
    private String phone;

    @JsonProperty("otp")
    private String otp;
}
