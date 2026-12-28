package com.thesis.backend.dto.product.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Thêm hoặc sửa một giá trị của thuộc tính. */
@Data
public class ProductAttributeValueRequest {
    @NotBlank(message = ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_EMPTY)
    @Size(max = 255, message = ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_INVALID_SIZE)
    @JsonProperty("value")
    private String value;
}
