package com.thesis.backend.dto.account.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AccountUpdateRoleRequest {
    @NotBlank(message = ErrorMessage.ACCOUNT_EMPTY_ROLE)
    @Pattern(regexp = "^[01]+$", message = ErrorMessage.ACCOUNT_ROLE_INVALID)
    @JsonProperty("role_code")
    private String roleCode;
}
