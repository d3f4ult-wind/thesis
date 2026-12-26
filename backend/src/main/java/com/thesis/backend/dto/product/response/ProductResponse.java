package com.thesis.backend.dto.product.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("shop_id")
    private UUID shopId;

    @JsonProperty("parent_id")
    private UUID parentId;

    @JsonProperty("product_category_id")
    private UUID productCategoryId;

    @JsonProperty("unit_id")
    private UUID unitId;

    @JsonProperty("code")
    private String code;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @JsonProperty("sale_price")
    private Long salePrice;

    @JsonProperty("cost_price")
    private Long costPrice;

    @JsonProperty("image_url")
    private String imageUrl;

    @JsonProperty("has_stock")
    private Boolean hasStock;

    @JsonProperty("validate_stock")
    private Boolean validateStock;

    @JsonProperty("min_stock")
    private Long minStock;

    @JsonProperty("max_stock")
    private Long maxStock;

    @JsonProperty("stock")
    private Long stock;

    @JsonProperty("attribute_value_ids")
    private List<UUID> attributeValueIds;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;

    @JsonProperty("updated_at")
    private OffsetDateTime updatedAt;
}
