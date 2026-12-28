package com.thesis.backend.dto.statistic.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một món bán chậm. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticSlowProductResponse {
    @JsonProperty("product_id")
    private UUID productId;

    @JsonProperty("product_code")
    private String productCode;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("unit_name")
    private String unitName;

    @JsonProperty("stock")
    private BigDecimal stock;

    /** Tiền vốn đang nằm trong món này = tồn x giá nhập. */
    @JsonProperty("stock_value")
    private Long stockValue;

    /** Ngày bán cuối, null = chưa bán lần nào. */
    @JsonProperty("last_sold_date")
    private LocalDate lastSoldDate;

    /** Bao nhiêu ngày chưa bán, null = chưa bán lần nào. */
    @JsonProperty("days_without_sale")
    private Long daysWithoutSale;
}
