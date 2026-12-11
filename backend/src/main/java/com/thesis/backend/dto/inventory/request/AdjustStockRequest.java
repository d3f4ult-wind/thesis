package com.thesis.backend.dto.inventory.request;

import com.thesis.backend.shared.constant.Limits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ InventoryDtos của dự án gốc (REFACTOR.md R02).
/**
 * Kiểm kê: nhập SỐ ĐẾM THỰC TẾ, hệ thống tự tính chênh lệch so với tồn trên máy.
 *
 * Ví dụ: hệ thống ghi 120, đếm thực tế được 118 -> {"productId":1,"actualQty":118,"note":"Hỏng 2 cây"}
 *        -> sổ kho ghi ADJUSTMENT -2.
 */
public record AdjustStockRequest(
        @NotNull Long productId,
        @NotNull @PositiveOrZero @Digits(integer = 7, fraction = 2) @DecimalMax(Limits.MAX_QTY) BigDecimal actualQty,
        @Size(max = 255) String note) {
}
