package com.thesis.backend.dto.catalog.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// Tách từ CatalogDtos của dự án gốc (REFACTOR.md R02).
/** Thêm / sửa nhóm hàng. Ví dụ: {"name":"Sơn"} */
public record CategoryRequest(@NotBlank @Size(max = 100) String name) {
}
