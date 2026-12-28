package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Gộp doanh thu theo ngày, tuần (bắt đầu thứ Hai), tháng hay năm. Tên phải khớp với hàm DATE_TRUNC của PostgreSQL. */
@Getter
@RequiredArgsConstructor
public enum EStatisticPeriod {
    DAY(0, "Ngày"),
    MONTH(1, "Tháng"),
    YEAR(2, "Năm"),
    WEEK(3, "Tuần");

    private final int value;
    private final String comment;
}
