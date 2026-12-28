package com.thesis.backend.dto.statistic.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Doanh thu của một ngày, một tuần, một tháng hoặc một năm: một cột trên biểu đồ. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticDetailResponse {
    @JsonProperty("from_date")
    private LocalDate fromDate;

    @JsonProperty("to_date")
    private LocalDate toDate;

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
