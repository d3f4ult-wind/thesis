package com.thesis.backend.dto.statistic.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticAccountResponse {
    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("account_phone")
    private String accountPhone;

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
}
