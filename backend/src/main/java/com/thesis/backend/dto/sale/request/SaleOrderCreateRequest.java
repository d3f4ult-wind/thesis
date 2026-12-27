package com.thesis.backend.dto.sale.request;

import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.enums.ESaleOrderStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SaleOrderCreateRequest {
    @NotEmpty(message = ErrorMessage.SALE_ORDER_EMPTY_PRODUCTS)
    @JsonProperty("products")
    private List<@NotNull(message = ErrorMessage.SALE_ORDER_EMPTY_PRODUCT) @Valid SaleOrderProductRequest> products;

    @JsonProperty("discount")
    private Long discount;

    @JsonProperty("status")
    private ESaleOrderStatus status;

    @Size(max = 255, message = ErrorMessage.SALE_ORDER_INVALID_NOTE_SIZE)
    @JsonProperty("note")
    private String note;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}
