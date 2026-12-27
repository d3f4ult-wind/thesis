package com.thesis.backend.shared.enums;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ESaleOrderStatus {
    PENDING(0, "Chờ xác nhận"),
    PAID(1, "Đã thanh toán"),
    CANCELLED(2, "Đã hủy");

    @EnumeratedValue
    private final int value;
    private final String comment;
}
