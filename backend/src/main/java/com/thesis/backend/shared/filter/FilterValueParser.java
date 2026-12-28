package com.thesis.backend.shared.filter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;

/**
 * Đổi chữ giao diện gửi lên thành đúng kiểu của cột: "100000" thành số, "2026-12-27" thành ngày.
 * Chữ không đổi được thì báo lỗi 400, không ghép thẳng vào câu SQL.
 */
public final class FilterValueParser {
    private FilterValueParser() {
    }

    public static FilterValueKind kindOf(Class<?> type) {
        if (type == String.class) {
            return FilterValueKind.STRING;
        }
        if (type == Integer.class || type == Long.class || type == Double.class || type == BigDecimal.class) {
            return FilterValueKind.NUMBER;
        }
        if (type == Boolean.class) {
            return FilterValueKind.BOOLEAN;
        }
        if (type == UUID.class) {
            return FilterValueKind.UUID;
        }
        if (type == LocalDate.class) {
            return FilterValueKind.DATE;
        }
        if (type == OffsetDateTime.class || type == LocalDateTime.class) {
            return FilterValueKind.DATETIME;
        }
        if (type.isEnum()) {
            return FilterValueKind.ENUM;
        }
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessage.FILTER_INVALID_CONFIG);
    }

    public static Object parse(String raw, Class<?> type) {
        if (raw == null || raw.isBlank()) {
            throw invalidValue();
        }
        String value = raw.trim();
        try {
            return switch (kindOf(type)) {
                case STRING -> value.toLowerCase(Locale.ROOT);
                case NUMBER -> parseNumber(value, type);
                case BOOLEAN -> parseBoolean(value);
                case UUID -> UUID.fromString(value);
                case DATE, DATETIME -> LocalDate.parse(value);
                case ENUM -> parseEnum(value, type);
            };
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw invalidValue();
        }
    }

    private static Object parseNumber(String value, Class<?> type) {
        if (type == Integer.class) {
            return Integer.valueOf(value);
        }
        if (type == Long.class) {
            return Long.valueOf(value);
        }
        if (type == Double.class) {
            return Double.valueOf(value);
        }
        return new BigDecimal(value);
    }

    private static Boolean parseBoolean(String value) {
        if (value.equalsIgnoreCase("true")) {
            return Boolean.TRUE;
        }
        if (value.equalsIgnoreCase("false")) {
            return Boolean.FALSE;
        }
        throw invalidValue();
    }

    private static Object parseEnum(String value, Class<?> type) {
        for (Object constant : type.getEnumConstants()) {
            if (((Enum<?>) constant).name().equalsIgnoreCase(value)) {
                return constant;
            }
        }
        throw invalidValue();
    }

    private static ResponseStatusException invalidValue() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_VALUE);
    }
}
