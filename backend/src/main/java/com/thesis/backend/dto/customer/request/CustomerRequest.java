package com.thesis.backend.dto.customer.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CustomerRequest {
    @Size(max = 64, message = ErrorMessage.CUSTOMER_INVALID_CODE_SIZE)
    @JsonProperty("code")
    private String code;

    @NotBlank(message = ErrorMessage.NAME_EMPTY)
    @Size(max = 255, message = ErrorMessage.NAME_INVALID_SIZE)
    @JsonProperty("name")
    private String name;

    @Size(max = 15, message = ErrorMessage.CUSTOMER_INVALID_PHONE_SIZE)
    @JsonProperty("phone")
    private String phone;
}
