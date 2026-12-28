package com.thesis.backend.dto.statistic.response;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Một món đã hết hoặc sắp hết hàng. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticStockAlertResponse {
    @JsonProperty("product_id")
    private UUID productId;

    @JsonProperty("product_code")
    private String productCode;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("unit_name")
    private String unitName;

    @JsonProperty("stock")
    private BigDecimal stock;

    @JsonProperty("min_stock")
    private BigDecimal minStock;
}
