package com.thesis.backend.dto.statistic.response;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Doanh thu của một danh mục. deleted = true là các món đã bị xoá hẳn ở bản cũ, không còn biết thuộc danh mục nào. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatisticCategoryResponse {
    @JsonProperty("category_id")
    private UUID categoryId;

    @JsonProperty("category_name")
    private String categoryName;

    @JsonProperty("deleted")
    private Boolean deleted;

    @JsonProperty("order_count")
    private Long orderCount;

    @JsonProperty("quantity")
    private BigDecimal quantity;

    @JsonProperty("revenue")
    private Long revenue;

    @JsonProperty("cost")
    private Long cost;

    @JsonProperty("profit")
    private Long profit;
}
