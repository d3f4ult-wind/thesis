package com.thesis.backend.service.stock;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.enums.EStockType;
import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

/** Khai báo các cột được lọc, tìm và sắp xếp ở sổ kho. */
public final class StockFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "product_id", new FilterField("product.id", UUID.class),
                    "type", new FilterField("type", EStockType.class),
                    "product_code", new FilterField("product.code", String.class),
                    "product_name", new FilterField("product.name", String.class),
                    "account_name", new FilterField("account.name", String.class),
                    "amount", new FilterField("amount", BigDecimal.class),
                    "note", new FilterField("note", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class)),
            List.of("product_code", "product_name", "note"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "seq"));

    private StockFilterConfig() {
    }
}
