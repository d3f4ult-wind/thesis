package com.thesis.backend.dto.statistic.response;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Doanh thu của một người bán. */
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
    private BigDecimal quantity;

    @JsonProperty("revenue")
    private Long revenue;

    @JsonProperty("cost")
    private Long cost;

    @JsonProperty("profit")
    private Long profit;
}
