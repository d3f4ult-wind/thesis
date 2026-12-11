package com.thesis.backend.dto.catalog.request;

import com.thesis.backend.shared.constant.Limits;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// Tách từ CatalogDtos của dự án gốc (REFACTOR.md R02).
/**
 * Thêm / sửa sản phẩm.
 *
 * Ví dụ: {"code":"SP100","name":"Vòi sen tắm","categoryId":6,"supplierId":2,"unit":"bộ",
 *         "salePrice":950000,"costPrice":700000,"lowStockThreshold":3,"initialStock":10}
 *
 * @param initialStock tồn đầu kỳ – CHỈ dùng khi thêm mới (ghi sổ kho loại OPENING);
 *                     khi sửa thì bỏ qua (muốn đổi tồn phải nhập hàng hoặc kiểm kê)
 */
public record ProductRequest(
        @Size(max = 50) String code,
        @NotBlank @Size(max = 200) String name,
        @NotNull Long categoryId,
        Long supplierId,
        @NotBlank @Size(max = 20) String unit,
        @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal salePrice,
        @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal costPrice,
        @PositiveOrZero @Digits(integer = 7, fraction = 2) @DecimalMax(Limits.MAX_QTY) BigDecimal lowStockThreshold,
        @PositiveOrZero @Digits(integer = 7, fraction = 2) @DecimalMax(Limits.MAX_QTY) BigDecimal initialStock) {
}
