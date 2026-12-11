package com.thesis.backend.dto.catalog.response;

import com.thesis.backend.entity.catalog.Product;
import com.thesis.backend.entity.catalog.StockStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// Tách từ CatalogDtos của dự án gốc (REFACTOR.md R02).
/** Sản phẩm trả về (dùng chung cho mọi API trả sản phẩm). Ví dụ JSON: design/frontendInstruction.md mục 4.5. */
public record ProductResponse(
        Long id, String code, String name,
        Long categoryId, String categoryName,
        Long supplierId, String supplierName,
        String unit, BigDecimal salePrice, BigDecimal costPrice,
        BigDecimal stockQty, BigDecimal lowStockThreshold, StockStatus stockStatus,
        // active: sản phẩm còn kinh doanh; categoryActive / supplierActive: nhóm / NPP còn dùng
        // (supplierActive = null khi sản phẩm không gắn NPP). Giao diện dùng để hiện "(đã ẩn)".
        boolean active, boolean categoryActive, Boolean supplierActive) {

    /**
     * Đổi entity -> DTO.
     * PHẢI gọi bên trong transaction vì category / supplier là LAZY (xem Product).
     */
    public static ProductResponse from(Product p) {
        return new ProductResponse(
                p.getId(), p.getCode(), p.getName(),
                p.getCategory().getId(), p.getCategory().getName(),
                // Nhà phân phối có thể null -> kiểm tra trước khi gọi getId() để tránh NullPointerException.
                p.getSupplier() == null ? null : p.getSupplier().getId(),
                p.getSupplier() == null ? null : p.getSupplier().getName(),
                p.getUnit(), p.getSalePrice(), p.getCostPrice(),
                p.getStockQty(), p.getLowStockThreshold(), p.stockStatus(),
                p.isActive(), p.getCategory().isActive(),
                p.getSupplier() == null ? null : p.getSupplier().isActive());
    }
}
