package com.thesis.backend.service.customer;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class CustomerFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "id", new FilterField("id", UUID.class),
                    "code", new FilterField("code", String.class),
                    "name", new FilterField("name", String.class),
                    "phone", new FilterField("phone", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class),
                    "updated_at", new FilterField("updatedAt", OffsetDateTime.class)),
            List.of("code", "name", "phone"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private CustomerFilterConfig() {
    }
}
