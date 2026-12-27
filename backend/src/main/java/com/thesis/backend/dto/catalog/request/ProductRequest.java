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
 * @param expectedSalePrice (25/12/2026) giá bán mà FORM SỬA đang hiện lúc mở ra – chỉ dùng khi sửa, null = không kiểm tra
 * @param expectedCostPrice giá nhập mà form sửa đang hiện lúc mở ra. Tại sao cần hai số này: form gửi lại TẤT CẢ các ô, kể cả ô
 *                     không sửa. Giả sử form mở lúc giá nhập 272.000, sau đó có phiếu nhập đổi thành 300.000; chủ chỉ sửa giá bán
 *                     rồi lưu -> form gửi kèm giá nhập cũ 272.000 và ghi đè mất giá mới. Máy chủ so hai số này với CSDL, thấy lệch
 *                     thì từ chối (409 CONCURRENT_UPDATE) để chủ mở lại form.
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
        @PositiveOrZero @Digits(integer = 7, fraction = 2) @DecimalMax(Limits.MAX_QTY) BigDecimal initialStock,
        @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal expectedSalePrice,
        @PositiveOrZero @Digits(integer = 11, fraction = 0) @DecimalMax(Limits.MAX_MONEY) BigDecimal expectedCostPrice) {
}
