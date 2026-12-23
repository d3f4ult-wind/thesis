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
        boolean active, boolean categoryActive, Boolean supplierActive,
        // (21/12/2026 – D24) "Phiên bản ảnh": null = sản phẩm chưa có ảnh; có giá trị = số mili-giây lúc lưu ảnh,
        // giao diện gắn vào đường dẫn ảnh (/api/products/{id}/image?v=...) để trình duyệt biết khi ảnh đổi.
        // Chỉ GET /api/products và GET /api/products/{id} điền giá trị này (ProductImageService.attachVersions).
        Long imageVersion) {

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
                p.getSupplier() == null ? null : p.getSupplier().isActive(),
                null);   // imageVersion: điền sau bằng ProductImageService.attachVersions (không đọc bảng ảnh ở đây)
    }

    /**
     * Tạo bản sao của sản phẩm này với "phiên bản ảnh" mới.
     * Record (bản ghi) của Java không sửa được giá trị sau khi tạo, nên muốn "đổi" một trường thì tạo bản sao.
     *
     * Ví dụ: p.withImageVersion(1797865525459L) -> giống hệt p, chỉ khác imageVersion.
     *
     * @param version phiên bản ảnh, null = không có ảnh
     */
    public ProductResponse withImageVersion(Long version) {
        return new ProductResponse(id, code, name, categoryId, categoryName, supplierId, supplierName,
                unit, salePrice, costPrice, stockQty, lowStockThreshold, stockStatus,
                active, categoryActive, supplierActive, version);
    }
}
