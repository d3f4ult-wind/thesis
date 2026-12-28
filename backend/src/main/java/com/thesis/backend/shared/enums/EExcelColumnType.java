package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Kiểu dữ liệu của một cột Excel. */
@Getter
@RequiredArgsConstructor
public enum EExcelColumnType {
    TEXT(0, "Văn bản"),
    NUMBER(1, "Số nguyên"),
    BOOLEAN(2, "Có hoặc Không"),
    DECIMAL(3, "Số, tối đa 2 số lẻ");

    private final int value;
    private final String comment;
}
