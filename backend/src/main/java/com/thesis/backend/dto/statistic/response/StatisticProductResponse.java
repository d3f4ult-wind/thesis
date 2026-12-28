package com.thesis.backend.dto.statistic.response;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Doanh thu của một sản phẩm. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticProductResponse {
    @JsonProperty("product_id")
    private UUID productId;

    @JsonProperty("product_code")
    private String productCode;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("unit_name")
    private String unitName;

    @JsonProperty("order_count")
    private Long orderCount;

    @JsonProperty("quantity")
    private BigDecimal quantity;

    @JsonProperty("revenue")
    private Long revenue;

    @JsonProperty("cost")
    private Long cost;

    @JsonProperty("profit")
    private Long profit;
}
