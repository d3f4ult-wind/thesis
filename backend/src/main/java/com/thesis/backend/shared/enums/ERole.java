package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ERole {
    MANAGE(0, "Quản lý"),
    SALE(1, "Bán hàng");

    private final int value;
    private final String comment;
}
