package com.thesis.backend.dto.product.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Biến thể này có thuộc tính nào, giá trị gì. Dùng khi tạo sản phẩm và biến thể cùng lúc, lúc chưa có id. */
@Data
public class ProductAttributeSelectionRequest {
    @NotBlank(message = ErrorMessage.PRODUCT_ATTRIBUTE_SELECTION_INVALID)
    @JsonProperty("name")
    private String name;

    @NotBlank(message = ErrorMessage.PRODUCT_ATTRIBUTE_SELECTION_INVALID)
    @JsonProperty("value")
    private String value;
}
