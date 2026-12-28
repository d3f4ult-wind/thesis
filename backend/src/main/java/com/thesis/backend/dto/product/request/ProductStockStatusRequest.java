package com.thesis.backend.dto.product.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Bật hoặc tắt theo dõi tồn. Tắt cho thứ không đếm được, ví dụ công lắp đặt. */
@Data
public class ProductStockStatusRequest {
    @NotNull(message = ErrorMessage.STOCK_EMPTY_STATUS)
    @JsonProperty("has_stock")
    private Boolean hasStock;
}
