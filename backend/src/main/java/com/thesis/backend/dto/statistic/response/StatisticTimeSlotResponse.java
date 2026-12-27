package com.thesis.backend.dto.statistic.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticTimeSlotResponse {
    @JsonProperty("value")
    private Integer value;

    @JsonProperty("order_count")
    private Long orderCount;

    @JsonProperty("revenue")
    private Long revenue;
}
