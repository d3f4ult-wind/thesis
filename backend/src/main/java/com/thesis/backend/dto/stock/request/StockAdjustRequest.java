package com.thesis.backend.dto.stock.request;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Dữ liệu gửi lên khi kiểm kê một món.
 *
 * Người dùng gõ SỐ ĐẾM ĐƯỢC trên kệ, không gõ số chênh. Máy tự trừ ra số chênh, đỡ nhẩm sai dấu.
 */
@Data
public class StockAdjustRequest {
    @NotNull(message = ErrorMessage.STOCK_EMPTY_PRODUCT)
    @JsonProperty("product_id")
    private UUID productId;

    @NotNull(message = ErrorMessage.STOCK_INVALID_ACTUAL)
    @DecimalMin(value = "0", message = ErrorMessage.STOCK_INVALID_ACTUAL)
    @DecimalMax(value = Limits.MAX_QUANTITY, message = ErrorMessage.STOCK_INVALID_ACTUAL)
    @Digits(integer = Limits.QUANTITY_INTEGER_DIGITS, fraction = Limits.QUANTITY_SCALE, message = ErrorMessage.STOCK_INVALID_ACTUAL)
    @JsonProperty("actual_stock")
    private BigDecimal actualStock;

    /** Tồn đang hiện trên màn hình lúc đếm. Khác tồn thật nghĩa là vừa có người bán hoặc nhập, phải đếm lại. */
    @NotNull(message = ErrorMessage.STOCK_INVALID_ACTUAL)
    @JsonProperty("expected_stock")
    private BigDecimal expectedStock;

    @Size(max = 255, message = ErrorMessage.STOCK_INVALID_NOTE_SIZE)
    @JsonProperty("note")
    private String note;
}
