package com.thesis.backend.shared.filter;

/** Tên cột mà giao diện gửi lên ứng với trường nào của entity ("product.code"), và trường đó kiểu gì. */
public record FilterField(String path, Class<?> type) {
}
