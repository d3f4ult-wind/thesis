package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Các loại file Excel nhập vào được. */
@Getter
@RequiredArgsConstructor
public enum EExcelImport {
    PRODUCT(0, "Sản phẩm"),
    STOCK_RECEIPT(1, "Hàng nhập");

    private final int value;
    private final String comment;
}
