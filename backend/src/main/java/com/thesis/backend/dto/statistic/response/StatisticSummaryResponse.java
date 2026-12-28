package com.thesis.backend.dto.statistic.response;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Các con số tổng của một kỳ. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticSummaryResponse {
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

    @JsonProperty("discount")
    private Long discount;
}
