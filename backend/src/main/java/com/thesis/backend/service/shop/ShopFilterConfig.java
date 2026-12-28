package com.thesis.backend.service.shop;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

/** Khai báo các cột được lọc, tìm và sắp xếp ở danh sách cửa hàng. */
public final class ShopFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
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
