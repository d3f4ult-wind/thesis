package com.thesis.backend.dto.statistic.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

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
