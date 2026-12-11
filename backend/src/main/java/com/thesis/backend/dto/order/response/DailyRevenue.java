package com.thesis.backend.dto.order.response;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/**
 * Doanh thu một ngày – "API nội bộ" cho module báo cáo (D13).
 *
 * @param day        ngày
 * @param orderCount số đơn hoàn thành
 * @param revenue    tổng doanh thu
 */
public record DailyRevenue(LocalDate day, long orderCount, BigDecimal revenue) {
}
