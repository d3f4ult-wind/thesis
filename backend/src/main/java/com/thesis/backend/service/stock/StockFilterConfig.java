package com.thesis.backend.service.stock;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class StockFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "product_id", new FilterField("product.id", UUID.class),
                    "product_code", new FilterField("product.code", String.class),
                    "product_name", new FilterField("product.name", String.class),
                    "account_name", new FilterField("account.name", String.class),
                    "account_phone", new FilterField("account.phone", String.class),
                    "amount", new FilterField("amount", Long.class),
                    "note", new FilterField("note", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class)),
            List.of("product_code", "product_name", "note"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private StockFilterConfig() {
    }
}
