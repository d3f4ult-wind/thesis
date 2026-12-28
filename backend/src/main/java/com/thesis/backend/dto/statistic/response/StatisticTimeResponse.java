package com.thesis.backend.dto.statistic.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Doanh thu theo giờ trong ngày và theo thứ trong tuần, để biết lúc nào đông khách. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticTimeResponse {
    @JsonProperty("hours")
    private List<StatisticTimeSlotResponse> hours;

    @JsonProperty("weekdays")
    private List<StatisticTimeSlotResponse> weekdays;
}
