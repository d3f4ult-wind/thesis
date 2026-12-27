package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EExcelImport {
    PRODUCT(0, "Sản phẩm"),
    STOCK_IMPORT(1, "Nhập kho"),
    STOCK_EXPORT(2, "Xuất kho");

    private final int value;
    private final String comment;
}
