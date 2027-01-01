package com.thesis.backend.service.money;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class MoneyFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "id", new FilterField("id", UUID.class),
                    "customer_id", new FilterField("customer.id", UUID.class),
                    "sale_order_code", new FilterField("saleOrder.code", String.class),
                    "account_name", new FilterField("account.name", String.class),
                    "account_phone", new FilterField("account.phone", String.class),
                    "amount", new FilterField("amount", Long.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class)),
            List.of("sale_order_code", "account_name", "account_phone"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private MoneyFilterConfig() {
    }
}
