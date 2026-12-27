package com.thesis.backend.dto.statistic.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticSummaryResponse {
    @JsonProperty("order_count")
    private Long orderCount;

    @JsonProperty("quantity")
    private Long quantity;

    @JsonProperty("revenue")
    private Long revenue;

    @JsonProperty("cost")
    private Long cost;

    @JsonProperty("profit")
    private Long profit;

    @JsonProperty("discount")
    private Long discount;
}
