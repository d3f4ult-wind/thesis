package com.thesis.backend.dto.shop.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ShopCreateRequest {
    @NotBlank(message = ErrorMessage.SHOP_EMPTY_NAME)
    @Size(max = 255, message = ErrorMessage.SHOP_INVALID_NAME_SIZE)
    @JsonProperty("name")
    private String name;

    @NotNull(message = ErrorMessage.SHOP_EMPTY_OWNER)
    @JsonProperty("owner_id")
    private UUID ownerId;
}
