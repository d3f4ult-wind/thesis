package com.thesis.backend.shared.filter;

/** Các phép so sánh khi lọc. LT là nhỏ hơn, LTE là nhỏ hơn hoặc bằng, GT và GTE ngược lại. */
public enum FilterType {
    NULL,
    NOT_NULL,
    EQUAL,
    NOT_EQUAL,
    CONTAIN,
    NOT_CONTAIN,
    START_WITH,
    END_WITH,
    LT,
    LTE,
    GT,
    GTE,
    IN,
    NOT_IN
}
