package com.thesis.backend.dto.product.request;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProductCreateRequest {
    @JsonProperty("parent_id")
    private UUID parentId;

    @JsonProperty("product_category_id")
    private UUID productCategoryId;

    @JsonProperty("unit_id")
    private UUID unitId;

    @Size(max = 64, message = ErrorMessage.PRODUCT_INVALID_CODE_SIZE)
    @JsonProperty("code")
    private String code;

    @NotBlank(message = ErrorMessage.NAME_EMPTY)
    @Size(max = 255, message = ErrorMessage.NAME_INVALID_SIZE)
    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @NotNull(message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @PositiveOrZero(message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @JsonProperty("sale_price")
    private Long salePrice;

    @NotNull(message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @PositiveOrZero(message = ErrorMessage.PRODUCT_INVALID_PRICE)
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

    @Min(value = -1_000_000_000L, message = ErrorMessage.STOCK_INVALID_INITIAL)
    @Max(value = 1_000_000_000L, message = ErrorMessage.STOCK_INVALID_INITIAL)
    @JsonProperty("stock")
    private Long stock;

    @JsonProperty("attribute_value_ids")
    private List<@NotNull(message = ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_INVALID) UUID> attributeValueIds;

    @JsonProperty("attributes")
    private List<@NotNull(message = ErrorMessage.PRODUCT_ATTRIBUTE_SELECTION_INVALID) @Valid ProductAttributeCreateRequest> attributes;

    @JsonProperty("attribute_values")
    private List<@NotNull(message = ErrorMessage.PRODUCT_ATTRIBUTE_SELECTION_INVALID) @Valid ProductAttributeSelectionRequest> attributeValues;

    @Valid
    @JsonProperty("unit")
    private ProductUnitTreeRequest unit;

    @JsonProperty("unit_name")
    private String unitName;

    @Size(max = 100, message = ErrorMessage.PRODUCT_TOO_MANY_VARIANTS)
    @JsonProperty("variants")
    private List<@NotNull(message = ErrorMessage.PRODUCT_VARIANT_INVALID) @Valid ProductVariantCreateRequest> variants;
}
