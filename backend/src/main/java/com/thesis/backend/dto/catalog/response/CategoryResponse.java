package com.thesis.backend.dto.catalog.response;

import com.thesis.backend.entity.catalog.Category;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// Tách từ CatalogDtos của dự án gốc (REFACTOR.md R02).
/** Nhóm hàng trả về. Ví dụ: {"id":8,"name":"Sơn"} */
public record CategoryResponse(Long id, String name, boolean active) {
    /** Đổi entity -> DTO. */
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.isActive());
    }
}
