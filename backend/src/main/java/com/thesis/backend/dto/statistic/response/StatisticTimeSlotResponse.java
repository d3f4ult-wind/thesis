package com.thesis.backend.dto.statistic.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Một khung giờ (0 đến 23) hoặc một thứ trong tuần (1 là thứ Hai, 7 là Chủ nhật). */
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
