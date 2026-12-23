package com.thesis.backend.dto.shop.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShopUpdateAdminRequest extends ShopUpdateRequest {
    @NotNull(message = ErrorMessage.SHOP_EMPTY_ACCOUNTS)
    @JsonProperty("accounts")
    private List<@NotNull(message = ErrorMessage.SHOP_EMPTY_ACCOUNT) @Valid ShopAccountRoleRequest> accounts;
}
