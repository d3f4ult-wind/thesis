package com.thesis.backend.service.errorlog;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

/** Khai báo các cột được lọc, tìm và sắp xếp ở nhật ký lỗi. */
public final class ErrorLogFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "code", new FilterField("code", String.class),
                    "path", new FilterField("path", String.class),
                    "error_type", new FilterField("errorType", String.class),
                    "resolved_at", new FilterField("resolvedAt", OffsetDateTime.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class)),
            List.of("code", "path", "error_type"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private ErrorLogFilterConfig() {
    }
}
