package com.thesis.backend.entity.shop;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

/** Khoá chính gồm hai cột (cửa hàng, tài khoản), nên một người chỉ có một dòng ở mỗi cửa hàng. */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShopAccountId implements Serializable {
    @Column(name = "shop_id", nullable = false)
    private UUID shopId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;
}
