package com.thesis.backend.dto.stock.request;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

/** Một dòng trong phiếu nhập hàng: món nào, bao nhiêu, giá nhập lần này. */
@Data
public class StockReceiptProductRequest {
    @NotNull(message = ErrorMessage.STOCK_EMPTY_PRODUCT)
    @JsonProperty("product_id")
    private UUID productId;

    @NotNull(message = ErrorMessage.QUANTITY_INVALID)
    @DecimalMin(value = Limits.MIN_QUANTITY, message = ErrorMessage.QUANTITY_INVALID)
    @DecimalMax(value = Limits.MAX_QUANTITY, message = ErrorMessage.QUANTITY_INVALID)
    @Digits(integer = Limits.QUANTITY_INTEGER_DIGITS, fraction = Limits.QUANTITY_SCALE, message = ErrorMessage.QUANTITY_INVALID)
    @JsonProperty("quantity")
    private BigDecimal quantity;

    @NotNull(message = ErrorMessage.STOCK_INVALID_COST_PRICE)
    @PositiveOrZero(message = ErrorMessage.STOCK_INVALID_COST_PRICE)
    @Max(value = Limits.MAX_MONEY, message = ErrorMessage.STOCK_INVALID_COST_PRICE)
    @JsonProperty("cost_price")
    private Long costPrice;
}
