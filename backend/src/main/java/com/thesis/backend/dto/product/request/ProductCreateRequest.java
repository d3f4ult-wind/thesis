package com.thesis.backend.dto.product.request;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Dữ liệu gửi lên khi tạo sản phẩm. Có parent_id = tạo một biến thể cho sản phẩm đã có.
 * Có "variants" = tạo sản phẩm gốc kèm luôn các biến thể trong một lần.
 */
@Data
public class ProductCreateRequest {
    @JsonProperty("parent_id")
    private UUID parentId;

    @JsonProperty("product_category_id")
    private UUID productCategoryId;

    @JsonProperty("supplier_id")
    private UUID supplierId;

    @Size(max = 64, message = ErrorMessage.PRODUCT_INVALID_CODE_SIZE)
    @JsonProperty("code")
    private String code;

    @NotBlank(message = ErrorMessage.NAME_EMPTY)
    @Size(max = 255, message = ErrorMessage.NAME_INVALID_SIZE)
    @JsonProperty("name")
    private String name;

    @Size(max = 2000, message = ErrorMessage.PRODUCT_INVALID_DESCRIPTION_SIZE)
    @JsonProperty("description")
    private String description;

    @NotNull(message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @PositiveOrZero(message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @Max(value = Limits.MAX_MONEY, message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @JsonProperty("sale_price")
    private Long salePrice;

    @NotNull(message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @PositiveOrZero(message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @Max(value = Limits.MAX_MONEY, message = ErrorMessage.PRODUCT_INVALID_PRICE)
    @JsonProperty("cost_price")
    private Long costPrice;

    @JsonProperty("image_url")
    private String imageUrl;

    @JsonProperty("has_stock")
    private Boolean hasStock;

    /** Ngưỡng sắp hết: tồn từ mức này trở xuống thì nhắc nhập hàng. Không gửi = 0 (chỉ nhắc khi hết). */
    @DecimalMin(value = "0", message = ErrorMessage.STOCK_INVALID_MIN)
    @DecimalMax(value = Limits.MAX_QUANTITY, message = ErrorMessage.STOCK_INVALID_MIN)
    @Digits(integer = Limits.QUANTITY_INTEGER_DIGITS, fraction = Limits.QUANTITY_SCALE, message = ErrorMessage.STOCK_INVALID_MIN)
    @JsonProperty("min_stock")
    private BigDecimal minStock;

    /** Tồn ban đầu lúc tạo sản phẩm. Sau này muốn đổi tồn thì phải nhập hàng hoặc kiểm kê, để sổ kho có lý do. */
    @DecimalMin(value = "0", message = ErrorMessage.STOCK_INVALID_INITIAL)
    @DecimalMax(value = Limits.MAX_QUANTITY, message = ErrorMessage.STOCK_INVALID_INITIAL)
    @Digits(integer = Limits.QUANTITY_INTEGER_DIGITS, fraction = Limits.QUANTITY_SCALE, message = ErrorMessage.STOCK_INVALID_INITIAL)
    @JsonProperty("stock")
    private BigDecimal stock;

    @JsonProperty("attribute_value_ids")
    private List<@NotNull(message = ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_INVALID) UUID> attributeValueIds;

    @JsonProperty("attributes")
    private List<@NotNull(message = ErrorMessage.PRODUCT_ATTRIBUTE_SELECTION_INVALID) @Valid ProductAttributeCreateRequest> attributes;

    @JsonProperty("attribute_values")
    private List<@NotNull(message = ErrorMessage.PRODUCT_ATTRIBUTE_SELECTION_INVALID) @Valid ProductAttributeSelectionRequest> attributeValues;

    /** Đơn vị tính: cái, bộ, m², mét. Để trống thì lấy "cái". */
    @Size(max = 50, message = ErrorMessage.PRODUCT_INVALID_UNIT_SIZE)
    @JsonProperty("unit_name")
    private String unitName;

    @Size(max = 100, message = ErrorMessage.PRODUCT_TOO_MANY_VARIANTS)
    @JsonProperty("variants")
    private List<@NotNull(message = ErrorMessage.PRODUCT_VARIANT_INVALID) @Valid ProductVariantCreateRequest> variants;
}
