package com.thesis.backend.service.stock;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

/** Khai báo các cột được lọc, tìm và sắp xếp ở danh sách phiếu nhập. */
public final class StockReceiptFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "code", new FilterField("code", String.class),
                    "note", new FilterField("note", String.class),
                    "supplier_id", new FilterField("supplier.id", UUID.class),
                    "account_name", new FilterField("account.name", String.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class)),
            List.of("code", "note", "account_name"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private StockReceiptFilterConfig() {
    }
}
