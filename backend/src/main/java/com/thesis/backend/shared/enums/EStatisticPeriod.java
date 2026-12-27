package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EStatisticPeriod {
    DAY(0, "Ngày"),
    MONTH(1, "Tháng"),
    YEAR(2, "Năm");

    private final int value;
    private final String comment;
}
