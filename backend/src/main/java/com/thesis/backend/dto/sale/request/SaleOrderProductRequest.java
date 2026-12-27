package com.thesis.backend.dto.sale.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

@Data
public class SaleOrderProductRequest {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("product_id")
    private UUID productId;

    @NotNull(message = ErrorMessage.SALE_ORDER_INVALID_QUANTITY)
    @Positive(message = ErrorMessage.SALE_ORDER_INVALID_QUANTITY)
    @Max(value = 1_000_000_000L, message = ErrorMessage.SALE_ORDER_INVALID_QUANTITY)
    @JsonProperty("product_quantity")
    private Long productQuantity;

    @PositiveOrZero(message = ErrorMessage.SALE_ORDER_INVALID_PRODUCT_DISCOUNT)
    @JsonProperty("product_discount")
    private Long productDiscount;
}
