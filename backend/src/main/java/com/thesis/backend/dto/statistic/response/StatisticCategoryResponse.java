package com.thesis.backend.dto.statistic.response;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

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
    private Long quantity;

    @JsonProperty("revenue")
    private Long revenue;

    @JsonProperty("cost")
    private Long cost;

    @JsonProperty("profit")
    private Long profit;
}
