package com.thesis.backend.service.product;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

/** Khai báo các cột được lọc, tìm và sắp xếp ở danh sách sản phẩm và tồn kho. */
public final class ProductFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.ofEntries(
                    Map.entry("id", new FilterField("id", UUID.class)),
                    Map.entry("has_stock", new FilterField("hasStock", Boolean.class)),
                    Map.entry("code", new FilterField("code", String.class)),
                    Map.entry("name", new FilterField("name", String.class)),
                    Map.entry("sale_price", new FilterField("salePrice", Long.class)),
                    Map.entry("cost_price", new FilterField("costPrice", Long.class)),
                    Map.entry("product_category_id", new FilterField("productCategory.id", UUID.class)),
                    Map.entry("parent_id", new FilterField("parent.id", UUID.class)),
                    Map.entry("supplier_id", new FilterField("supplier.id", UUID.class)),
                    Map.entry("is_active", new FilterField("isActive", Boolean.class)),
                    Map.entry("created_at", new FilterField("createdAt", OffsetDateTime.class)),
                    Map.entry("updated_at", new FilterField("updatedAt", OffsetDateTime.class))),
            List.of("name", "code"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private ProductFilterConfig() {
    }
}
