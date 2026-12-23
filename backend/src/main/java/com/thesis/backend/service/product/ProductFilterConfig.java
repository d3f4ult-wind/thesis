package com.thesis.backend.service.product;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class ProductFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "code", new FilterField("code", String.class),
                    "name", new FilterField("name", String.class),
                    "sale_price", new FilterField("salePrice", Long.class),
                    "cost_price", new FilterField("costPrice", Long.class),
                    "product_category_id", new FilterField("productCategory.id", UUID.class),
                    "parent_id", new FilterField("parent.id", UUID.class),
                    "unit_id", new FilterField("unit.id", UUID.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class),
                    "updated_at", new FilterField("updatedAt", OffsetDateTime.class)),
            List.of("name", "code"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private ProductFilterConfig() {
    }
}
