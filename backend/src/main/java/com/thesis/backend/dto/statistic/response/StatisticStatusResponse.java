package com.thesis.backend.dto.statistic.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.ESaleOrderStatus;

import lombok.*;

/** Số đơn và tổng tiền theo trạng thái, để chủ thấy có nhiều đơn bị huỷ không. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticStatusResponse {
    @JsonProperty("status")
    private ESaleOrderStatus status;

    @JsonProperty("order_count")
    private Long orderCount;

    /** Tổng tiền của các đơn ở trạng thái này. Với đơn đã huỷ là số tiền không được tính vào doanh thu. */
    @JsonProperty("total_amount")
    private Long totalAmount;
}
