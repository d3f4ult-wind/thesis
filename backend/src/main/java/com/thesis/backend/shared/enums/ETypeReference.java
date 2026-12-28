package com.thesis.backend.shared.enums;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Một dòng nhật ký thao tác nói về cái gì. ACCOUNT không thuộc cửa hàng nào, chỉ quản trị viên xem. */
@Getter
@RequiredArgsConstructor
public enum ETypeReference {
    PRODUCT(0),
    SHOP(1),
    STOCK(2),
    SALE_ORDER(3),
    SUPPLIER(4),
    ACCOUNT(5);

    @EnumeratedValue
    private final int value;
}
