package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EExcelColumnType {
    TEXT(0, "Văn bản"),
    NUMBER(1, "Số nguyên"),
    BOOLEAN(2, "Có hoặc Không");

    private final int value;
    private final String comment;
}
