package com.thesis.backend.service.shop;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class ShopFilterConfig {
    public static final FilterConfig ADMIN_CONFIG = new FilterConfig(
            Map.of(
                    "name", new FilterField("name", String.class),
                    "owner_id", new FilterField("owner.id", UUID.class),
                    "owner_phone", new FilterField("owner.phone", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class),
                    "updated_at", new FilterField("updatedAt", OffsetDateTime.class)),
            List.of("name", "owner_phone"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    public static final FilterConfig MANAGE_CONFIG = new FilterConfig(
            Map.of(
                    "name", new FilterField("name", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class),
                    "updated_at", new FilterField("updatedAt", OffsetDateTime.class)),
            List.of("name"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private ShopFilterConfig() {
    }
}
