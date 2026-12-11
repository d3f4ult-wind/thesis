package com.thesis.backend.dto.order.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/** Cách xếp hạng hàng bán chạy: theo số lượng hoặc theo doanh thu. */
public enum SalesRankBy { QUANTITY, REVENUE }
