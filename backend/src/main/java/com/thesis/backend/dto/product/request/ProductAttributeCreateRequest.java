package com.thesis.backend.dto.product.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Tạo thuộc tính cho sản phẩm có nhiều loại, ví dụ tên "Màu", các giá trị "Trắng", "Xanh". */
@Data
public class ProductAttributeCreateRequest {
    @NotBlank(message = ErrorMessage.NAME_EMPTY)
    @Size(max = 255, message = ErrorMessage.NAME_INVALID_SIZE)
    @JsonProperty("name")
    private String name;

    @JsonProperty("values")
    private List<@NotBlank(message = ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_EMPTY) @Size(max = 255, message = ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_INVALID_SIZE) String> values;
}
