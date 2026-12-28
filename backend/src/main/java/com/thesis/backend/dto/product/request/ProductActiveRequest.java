package com.thesis.backend.dto.product.request;

import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Ngừng kinh doanh (is_active = false) hoặc kinh doanh lại (true) một hay nhiều sản phẩm.
 * Không có chức năng xoá hẳn: đơn cũ và sổ kho vẫn phải tra được món đó.
 */
@Data
public class ProductActiveRequest {
    @NotEmpty(message = ErrorMessage.PRODUCT_EMPTY_IDS)
    @JsonProperty("ids")
    private Set<@NotNull(message = ErrorMessage.PRODUCT_NOT_FOUND) UUID> ids;

    @NotNull(message = ErrorMessage.EMPTY_ACTIVE)
    @JsonProperty("is_active")
    private Boolean isActive;
}
