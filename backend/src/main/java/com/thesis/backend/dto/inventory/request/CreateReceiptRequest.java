package com.thesis.backend.dto.inventory.request;

import com.thesis.backend.shared.constant.Limits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ InventoryDtos của dự án gốc (REFACTOR.md R02).
/**
 * Tạo phiếu nhập hàng.
 *
 * Ví dụ: {"supplierId":1,"note":"Nhập đầu tháng","updateCostPrice":true,
 *         "items":[{"productId":1,"quantity":50,"costPrice":32000}]}
 *
 * @param supplierId      nhà phân phối, không bắt buộc
 * @param updateCostPrice null hoặc true = giá nhập của sản phẩm đổi theo giá nhập lần này
 * @param items           ít nhất 1 dòng (@NotEmpty); @Valid = kiểm tra cả từng dòng bên trong
 * @param clientRequestId (25/12/2026) mã ngẫu nhiên của phiếu do trình duyệt sinh, để bấm lưu lại không cộng kho hai lần
 *                        (giải thích đầy đủ: CreateOrderRequest). null = không kiểm tra.
 */
public record CreateReceiptRequest(
        Long supplierId,
        @Size(max = 500) String note,
        Boolean updateCostPrice,
        @NotEmpty @Size(max = 200) @Valid List<@NotNull Item> items,
        @Pattern(regexp = Limits.UUID_REGEX, message = Limits.UUID_MESSAGE) String clientRequestId) {

    /**
     * Một dòng của phiếu nhập.
     *
     * @param quantity  @Positive: phải > 0
     * @param costPrice giá nhập, >= 0
     */
    public record Item(
            @NotNull Long productId,
            @NotNull @Positive @Digits(integer = 7, fraction = 2) @DecimalMax(Limits.MAX_QTY) BigDecimal quantity,
            @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal costPrice) {
    }
}
