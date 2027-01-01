package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EAiModel {
    GEMINI_3_1_FLASH_LITE("gemini-3.1-flash-lite", "Gemini 3.1 Flash-Lite"),
    GEMINI_3_5_FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite"),
    GEMINI_3_8_FLASH("gemini-3.8-flash", "Gemini 3.8 Flash"),
    GEMINI_4_CARBON("gemini-4-carbon", "Gemini 4 Carbon");

    private final String code;
    private final String name;
}
