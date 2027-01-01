package com.thesis.backend.service.history;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class ActionHistoryFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "account_name", new FilterField("account.name", String.class),
                    "account_phone", new FilterField("account.phone", String.class),
                    "type", new FilterField("type", ETypeReference.class),
                    "action", new FilterField("action", String.class),
                    "detail", new FilterField("detail", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class)),
            List.of("account_name", "account_phone", "action", "detail"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private ActionHistoryFilterConfig() {
    }
}
