package com.thesis.backend.dto.sale.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** Lý do huỷ đơn, không bắt buộc. Có ghi thì cuối tháng nhìn lại còn biết vì sao huỷ. */
@Data
public class SaleOrderCancelRequest {
    @Size(max = 200, message = ErrorMessage.SALE_ORDER_INVALID_REASON_SIZE)
    @JsonProperty("reason")
    private String reason;
}
