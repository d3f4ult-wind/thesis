package com.thesis.backend.dto.shop.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.service.account.RoleService;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/** Gán một người vào cửa hàng. roleCode là chuỗi 0 và 1, xem enum ERole: "11" là chủ, "01" là nhân viên. */
@Data
public class ShopAccountRoleRequest {
    @NotNull(message = ErrorMessage.SHOP_EMPTY_ACCOUNT)
    @JsonProperty("account_id")
    private UUID accountId;

    @NotBlank(message = ErrorMessage.SHOP_EMPTY_ROLE)
    @Pattern(regexp = RoleService.ROLE_CODE_PATTERN, message = ErrorMessage.SHOP_ROLE_INVALID)
    @JsonProperty("role_code")
    private String roleCode;
}
