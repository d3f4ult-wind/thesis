package com.thesis.backend.dto.statistic.response;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.EStatisticPeriod;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticRevenueResponse {
    @JsonProperty("period")
    private EStatisticPeriod period;

    @JsonProperty("previous_from_date")
    private LocalDate previousFromDate;

    @JsonProperty("previous_to_date")
    private LocalDate previousToDate;

    @JsonProperty("summary")
    private StatisticSummaryResponse summary;

    @JsonProperty("previous_summary")
    private StatisticSummaryResponse previousSummary;

    @JsonProperty("details")
    private List<StatisticDetailResponse> details;

    @JsonProperty("statuses")
    private List<StatisticStatusResponse> statuses;
}
