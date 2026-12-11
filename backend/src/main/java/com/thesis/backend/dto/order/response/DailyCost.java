package com.thesis.backend.dto.order.response;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/**
 * Giá vốn một ngày – "API nội bộ" cho báo cáo lợi nhuận gộp (D13).
 *
 * @param cost Σ (giá nhập lúc bán × số lượng) của các món bán trong ngày
 */
public record DailyCost(LocalDate day, BigDecimal cost) {
}
