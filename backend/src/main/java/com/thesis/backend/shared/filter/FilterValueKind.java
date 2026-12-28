package com.thesis.backend.shared.filter;

/** Các kiểu giá trị lọc được. Mỗi kiểu chỉ dùng được một số phép so sánh. */
public enum FilterValueKind {
    STRING,
    NUMBER,
    BOOLEAN,
    UUID,
    DATE,
    DATETIME,
    ENUM
}
