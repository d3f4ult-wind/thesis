package com.thesis.backend.dto.statistic.response;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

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

    @JsonProperty("has_stock")
    private Boolean hasStock;

    @JsonProperty("stock")
    private Long stock;

    @JsonProperty("min_stock")
    private Long minStock;

    @JsonProperty("max_stock")
    private Long maxStock;
}
