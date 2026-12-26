package com.thesis.backend.dto.stock.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StockCreateRequest {
    @NotNull(message = ErrorMessage.STOCK_EMPTY_PRODUCT)
    @JsonProperty("product_id")
    private UUID productId;

    @NotNull(message = ErrorMessage.STOCK_INVALID_AMOUNT)
    @Positive(message = ErrorMessage.STOCK_INVALID_AMOUNT)
    @Max(value = 1_000_000_000L, message = ErrorMessage.STOCK_INVALID_AMOUNT)
    @JsonProperty("amount")
    private Long amount;

    @Size(max = 255, message = ErrorMessage.STOCK_INVALID_NOTE_SIZE)
    @JsonProperty("note")
    private String note;
}
