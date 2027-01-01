package com.thesis.backend.shared.enums;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ETypeReference {
    PRODUCT(0),
    SHOP(1),
    STOCK(2),
    SALE_ORDER(3),
    CUSTOMER(4),
    MONEY(5);

    @EnumeratedValue
    private final int value;
}
