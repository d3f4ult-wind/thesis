package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Các thư mục trong kho file. isPublic = ai có đường dẫn cũng xem được. */
@Getter
@RequiredArgsConstructor
public enum EStorageFolder {
    PRODUCT("product/", true);

    private final String path;
    private final boolean isPublic;
}
