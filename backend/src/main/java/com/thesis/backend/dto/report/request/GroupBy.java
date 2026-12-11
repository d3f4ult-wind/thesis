package com.thesis.backend.dto.report.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/** Gộp số liệu theo: ngày / tuần (bắt đầu thứ Hai) / tháng. */
public enum GroupBy { DAY, WEEK, MONTH }
