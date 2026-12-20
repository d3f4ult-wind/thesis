package com.thesis.backend.service.account;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class AccountFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "phone", new FilterField("phone", String.class),
                    "role_code", new FilterField("roleCode", String.class),
                    "is_active", new FilterField("isActive", Boolean.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class),
                    "updated_at", new FilterField("updatedAt", OffsetDateTime.class)),
            List.of("phone"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private AccountFilterConfig() {
    }
}
