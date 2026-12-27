package com.thesis.backend.service.sale;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.enums.ESaleOrderStatus;
import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class SaleOrderFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "id", new FilterField("id", UUID.class),
                    "code", new FilterField("code", String.class),
                    "status", new FilterField("status", ESaleOrderStatus.class),
                    "discount", new FilterField("discount", Long.class),
                    "note", new FilterField("note", String.class),
                    "account_phone", new FilterField("account.phone", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class),
                    "updated_at", new FilterField("updatedAt", OffsetDateTime.class)),
            List.of("code", "note", "account_phone"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private SaleOrderFilterConfig() {
    }
}
