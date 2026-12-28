package com.thesis.backend.service.sale;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;

import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.shared.enums.EPaymentMethod;
import com.thesis.backend.shared.enums.ESaleOrderStatus;
import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

/**
 * Khai báo danh sách đơn được lọc và sắp xếp theo những cột nào.
 * Cột không có trong đây thì giao diện gửi lên cũng bị từ chối, nên không ai lọc theo cột bí mật được.
 *
 * @see SaleOrder
 */
public final class SaleOrderFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.ofEntries(
                    Map.entry("id", new FilterField("id", UUID.class)),
                    Map.entry("code", new FilterField("code", String.class)),
                    Map.entry("status", new FilterField("status", ESaleOrderStatus.class)),
                    Map.entry("payment_method", new FilterField("paymentMethod", EPaymentMethod.class)),
                    Map.entry("customer_name", new FilterField("customerName", String.class)),
                    Map.entry("customer_phone", new FilterField("customerPhone", String.class)),
                    Map.entry("total_amount", new FilterField("totalAmount", Long.class)),
                    Map.entry("note", new FilterField("note", String.class)),
                    Map.entry("account_id", new FilterField("account.id", UUID.class)),
                    Map.entry("account_name", new FilterField("account.name", String.class)),
                    Map.entry("created_at", new FilterField("createdAt", OffsetDateTime.class))),
            // Ô tìm kiếm quét các cột này
            List.of("code", "customer_name", "customer_phone", "note", "account_name"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private SaleOrderFilterConfig() {
    }
}
