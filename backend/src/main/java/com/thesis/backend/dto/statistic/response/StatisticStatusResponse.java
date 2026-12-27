package com.thesis.backend.dto.statistic.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.ESaleOrderStatus;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticStatusResponse {
    @JsonProperty("status")
    private ESaleOrderStatus status;

    @JsonProperty("order_count")
    private Long orderCount;
}
