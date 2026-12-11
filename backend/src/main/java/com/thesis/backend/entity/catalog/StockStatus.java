package com.thesis.backend.entity.catalog;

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
 * Tình trạng tồn kho. "enum" = kiểu chỉ nhận một trong vài giá trị cố định.
 * IN_STOCK = còn hàng, LOW = sắp hết (tồn <= ngưỡng), OUT = hết hàng (tồn <= 0).
 */
public enum StockStatus { IN_STOCK, LOW, OUT }
