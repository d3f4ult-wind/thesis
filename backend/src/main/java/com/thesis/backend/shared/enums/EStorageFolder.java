package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EStorageFolder {
    PRODUCT("product/", true);

    private final String path;
    private final boolean isPublic;
}
