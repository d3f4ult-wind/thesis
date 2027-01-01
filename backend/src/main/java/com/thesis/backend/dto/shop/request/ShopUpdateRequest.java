package com.thesis.backend.dto.shop.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ShopUpdateRequest {
    @NotBlank(message = ErrorMessage.SHOP_EMPTY_NAME)
    @Size(max = 255, message = ErrorMessage.SHOP_INVALID_NAME_SIZE)
    @JsonProperty("name")
    private String name;

    @Size(max = 500, message = ErrorMessage.SHOP_INVALID_ADDRESS_SIZE)
    @JsonProperty("address")
    private String address;
}
