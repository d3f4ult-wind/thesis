package com.thesis.backend.dto.order.request;

import com.thesis.backend.shared.constant.Limits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/**
 * THU NỢ / thu tiền còn lại.
 *
 * @param paidAmount TỔNG tiền khách đã trả từ đầu tới giờ (KHÔNG phải số trả thêm lần này).
 *                   Ví dụ: đã cọc 200.000, hôm nay trả thêm 300.000 -> gửi 500.000.
 *                   Tại sao gửi tổng? Mạng chập chờn khiến frontend gửi lặp 2 lần thì kết quả vẫn đúng;
 *                   còn gửi "cộng thêm" thì sẽ bị cộng 2 lần.
 */
public record UpdatePaymentRequest(@NotNull @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal paidAmount,
                                   @Size(max = 500) String note) {
}
