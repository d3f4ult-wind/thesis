package com.thesis.backend.service.history;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

/** Khai báo các cột được lọc, tìm và sắp xếp ở nhật ký thao tác. */
public final class ActionHistoryFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "account_name", new FilterField("accountName", String.class),
                    "type", new FilterField("type", ETypeReference.class),
                    "reference_id", new FilterField("referenceId", UUID.class),
                    "action", new FilterField("action", String.class),
                    "detail", new FilterField("detail", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class)),
            List.of("account_name", "action", "detail"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private ActionHistoryFilterConfig() {
    }
}
