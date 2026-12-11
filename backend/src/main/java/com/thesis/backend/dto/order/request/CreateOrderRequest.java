package com.thesis.backend.dto.order.request;

import com.thesis.backend.entity.order.PaymentMethod;
import com.thesis.backend.shared.constant.Limits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/**
 * XÁC NHẬN ĐƠN (D18): frontend gửi toàn bộ giỏ hàng + thông tin thanh toán trong một lần.
 *
 * Không có "sellerId": người bán = người đang đăng nhập (D15), controller tự lấy. Nếu client lỡ gửi
 * trường lạ, Spring Boot bỏ qua (mặc định không báo lỗi trường không khai báo).
 *
 * @param paymentMethod      CASH / TRANSFER, bắt buộc
 * @param discountAmount     giảm giá trên tổng đơn, null = 0
 * @param paidAmount         tiền khách đã trả. null = trả đủ; nhỏ hơn tổng = đặt cọc / nợ; 0 = nợ toàn bộ
 * @param allowNegativeStock true = người bán xác nhận "vẫn bán" dù hệ thống báo không đủ tồn
 *                           (sổ sách lệch so với thực tế); "boolean" thường nên không gửi thì = false
 * @param items              các món, ít nhất 1
 */
public record CreateOrderRequest(
        @Size(max = 100) String customerName,
        @Size(max = 20) @Pattern(regexp = Limits.PHONE_REGEX, message = Limits.PHONE_MESSAGE) String customerPhone,
        @NotNull PaymentMethod paymentMethod,
        @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal discountAmount,
        @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal paidAmount,
        @Size(max = 500) String note,
        boolean allowNegativeStock,
        @NotEmpty @Size(max = 200) @Valid List<@NotNull Item> items) {

    /**
     * Một món trong giỏ.
     *
     * @param unitPrice giá bán thực tế; null = dùng giá niêm yết của sản phẩm
     */
    public record Item(
            @NotNull Long productId,
            @NotNull @Positive @Digits(integer = 7, fraction = 2) @DecimalMax(Limits.MAX_QTY) BigDecimal quantity,
            @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal unitPrice) {
    }
}
