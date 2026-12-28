package com.thesis.backend.dto.sale.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Dữ liệu gửi lên khi thu nợ.
 *
 * Ví dụ: đơn 1.390.000, đã trả 1.000.000, khách đưa thêm 390.000
 *   -> paid_amount = 1.390.000 (TỔNG sau lần thu này), expected_paid_amount = 1.000.000 (số đang hiện trên màn hình).
 */
@Data
public class SaleOrderPaymentRequest {
    @NotNull(message = ErrorMessage.SALE_ORDER_INVALID_PAID_AMOUNT)
    @PositiveOrZero(message = ErrorMessage.SALE_ORDER_INVALID_PAID_AMOUNT)
    @JsonProperty("paid_amount")
    private Long paidAmount;

    /**
     * Số "đã trả" mà người bấm đang nhìn thấy. Khác số trong database nghĩa là có người vừa thu trước,
     * máy chủ từ chối để không ghi đè mất lần thu đó.
     */
    @NotNull(message = ErrorMessage.SALE_ORDER_INVALID_PAID_AMOUNT)
    @JsonProperty("expected_paid_amount")
    private Long expectedPaidAmount;

    /** Bắt buộc khi sửa GIẢM số đã trả. Thu thêm thì không cần. */
    @Size(max = 200, message = ErrorMessage.SALE_ORDER_INVALID_REASON_SIZE)
    @JsonProperty("reason")
    private String reason;
}
