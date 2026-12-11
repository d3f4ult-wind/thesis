package com.thesis.backend.dto.catalog.response;

import com.thesis.backend.entity.catalog.Supplier;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// Tách từ CatalogDtos của dự án gốc (REFACTOR.md R02).
/** Nhà phân phối trả về. */
public record SupplierResponse(Long id, String name, String phone, String address, String note, boolean active) {
    public static SupplierResponse from(Supplier s) {
        return new SupplierResponse(s.getId(), s.getName(), s.getPhone(), s.getAddress(), s.getNote(),
                s.isActive());
    }
}
