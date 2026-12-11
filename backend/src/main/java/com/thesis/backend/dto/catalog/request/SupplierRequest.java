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
/** Thêm / sửa nhà phân phối. Chỉ name bắt buộc. */
public record SupplierRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 20) @Pattern(regexp = Limits.PHONE_REGEX, message = Limits.PHONE_MESSAGE) String phone,
        @Size(max = 255) String address,
        @Size(max = 500) String note) {
}
