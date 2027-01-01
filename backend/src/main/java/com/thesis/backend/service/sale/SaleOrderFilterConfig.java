package com.thesis.backend.service.sale;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.enums.ESaleOrderStatus;
import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

public final class SaleOrderFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.ofEntries(
                    Map.entry("id", new FilterField("id", UUID.class)),
                    Map.entry("code", new FilterField("code", String.class)),
                    Map.entry("status", new FilterField("status", ESaleOrderStatus.class)),
                    Map.entry("discount", new FilterField("discount", Long.class)),
                    Map.entry("paid_amount", new FilterField("paidAmount", Long.class)),
                    Map.entry("debt_amount", new FilterField("debtAmount", Long.class)),
                    Map.entry("customer_id", new FilterField("customer.id", UUID.class)),
                    Map.entry("customer_code", new FilterField("customer.code", String.class)),
                    Map.entry("customer_name", new FilterField("customer.name", String.class)),
                    Map.entry("note", new FilterField("note", String.class)),
                    Map.entry("account_name", new FilterField("account.name", String.class)),
                    Map.entry("account_phone", new FilterField("account.phone", String.class)),
                    Map.entry("created_at", new FilterField("createdAt", OffsetDateTime.class)),
                    Map.entry("updated_at", new FilterField("updatedAt", OffsetDateTime.class))),
            List.of("code", "note", "account_name", "account_phone", "customer_code", "customer_name"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private SaleOrderFilterConfig() {
    }
}
