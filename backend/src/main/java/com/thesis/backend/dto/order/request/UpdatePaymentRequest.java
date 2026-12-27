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
 * THU NỢ / thu tiền còn lại / CHỦ sửa lại số đã trả khi lỡ ghi nhầm.
 *
 * @param paidAmount TỔNG tiền khách đã trả từ đầu tới giờ (KHÔNG phải số trả thêm lần này).
 *                   Ví dụ: đã cọc 200.000, hôm nay trả thêm 300.000 -> gửi 500.000.
 *                   Tại sao gửi tổng? Mạng chập chờn khiến frontend gửi lặp 2 lần thì kết quả vẫn đúng;
 *                   còn gửi "cộng thêm" thì sẽ bị cộng 2 lần.
 * @param expectedPaidAmount (25/12/2026) số "Khách đã trả" mà MÀN HÌNH ĐANG HIỆN lúc bấm lưu.
 *                   Ví dụ: Bố và Mẹ cùng mở một đơn đang ghi "đã trả 200.000". Bố thu 300.000 -> CSDL thành 500.000.
 *                   Màn hình của Mẹ vẫn là 200.000. Mẹ thu 400.000 -> gửi paidAmount = 600.000, expectedPaidAmount = 200.000.
 *                   Máy chủ thấy 200.000 khác 500.000 đang lưu -> từ chối (409 CONCURRENT_UPDATE), màn hình tải lại đơn.
 *                   Nếu không có số này, 600.000 sẽ ghi đè lên 500.000 -> mất 300.000 đồng trên sổ mà không ai biết.
 *                   @NotNull: bắt buộc gửi, để không ai "quên" bước kiểm tra này.
 * @param note       ghi chú (không bắt buộc). RIÊNG khi CHỦ giảm số đã trả thì đây là LÝ DO và bắt buộc phải có.
 */
public record UpdatePaymentRequest(@NotNull @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal paidAmount,
                                   @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal expectedPaidAmount,
                                   @Size(max = 500) String note) {
}
