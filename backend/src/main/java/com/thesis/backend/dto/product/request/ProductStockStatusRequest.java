package com.thesis.backend.dto.product.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProductStockStatusRequest {
    @NotNull(message = ErrorMessage.STOCK_EMPTY_STATUS)
    @JsonProperty("has_stock")
    private Boolean hasStock;
}
