package com.thesis.backend.dto.product.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Sản phẩm trả về giao diện. Người gọi là nhân viên thì costPrice luôn là null. */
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

    @JsonProperty("supplier_id")
    private UUID supplierId;

    @JsonProperty("unit_name")
    private String unitName;

    @JsonProperty("code")
    private String code;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @JsonProperty("sale_price")
    private Long salePrice;

    /** Giá nhập. Để null khi người xem là nhân viên. */
    @JsonProperty("cost_price")
    private Long costPrice;

    @JsonProperty("image_url")
    private String imageUrl;

    @JsonProperty("has_stock")
    private Boolean hasStock;

    /** Ngưỡng sắp hết. */
    @JsonProperty("min_stock")
    private BigDecimal minStock;

    @JsonProperty("stock")
    private BigDecimal stock;

    /** false = đã ngừng kinh doanh. */
    @JsonProperty("is_active")
    private Boolean isActive;

    @JsonProperty("attribute_value_ids")
    private List<UUID> attributeValueIds;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;

    @JsonProperty("updated_at")
    private OffsetDateTime updatedAt;
}
