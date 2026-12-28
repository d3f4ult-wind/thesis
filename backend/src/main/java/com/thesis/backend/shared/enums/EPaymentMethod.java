package com.thesis.backend.shared.enums;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Khách trả bằng gì: quán nhận tiền mặt và chuyển khoản (câu phỏng vấn số 10). */
@Getter
@RequiredArgsConstructor
public enum EPaymentMethod {
    CASH(0, "Tiền mặt"),
    TRANSFER(1, "Chuyển khoản");

    @EnumeratedValue
    private final int value;
    private final String comment;
}
