package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ERole {
    ADMIN(0),
    MANAGE(1),
    SALE(2);

    private final int value;
}
