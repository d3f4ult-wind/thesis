package com.thesis.backend.service.account;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.FilterField;

/** Khai báo các cột được lọc, tìm và sắp xếp ở danh sách tài khoản. */
public final class AccountFilterConfig {
    public static final FilterConfig CONFIG = new FilterConfig(
            Map.of(
                    "name", new FilterField("name", String.class),
                    "phone", new FilterField("phone", String.class),
                    "is_admin", new FilterField("isAdmin", Boolean.class),
                    "is_active", new FilterField("isActive", Boolean.class),
                    "created_at", new FilterField("createdAt", OffsetDateTime.class),
                    "updated_at", new FilterField("updatedAt", OffsetDateTime.class)),
            List.of("name", "phone"),
            "created_at",
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private AccountFilterConfig() {
    }
}
