package com.thesis.backend.dto.statistic.response;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.EStatisticPeriod;

import lombok.*;

/** Số liệu cho trang Thống kê: tổng kỳ này, tổng kỳ trước để so, và từng cột của biểu đồ. */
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

    /** Khách đã trả bao nhiêu trong tổng doanh thu của kỳ. */
    @JsonProperty("paid_amount")
    private Long paidAmount;

    /** Khách còn nợ bao nhiêu trên các đơn của kỳ. */
    @JsonProperty("debt_amount")
    private Long debtAmount;
}
