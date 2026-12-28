package com.thesis.backend.dto.shop.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Chủ sửa thông tin in trên hoá đơn và sổ doanh thu. Trường nào không gửi lên thì giữ nguyên. */
@Data
public class ShopUpdateRequest {
    @NotBlank(message = ErrorMessage.SHOP_EMPTY_NAME)
    @Size(max = 255, message = ErrorMessage.SHOP_INVALID_NAME_SIZE)
    @JsonProperty("name")
    private String name;

    /** Dòng ngành hàng in dưới tên quán. Trường này và ba trường dưới: không gửi = giữ nguyên, gửi rỗng = xoá trắng. */
    @Size(max = 500, message = ErrorMessage.SHOP_INVALID_DESCRIPTION)
    @JsonProperty("description")
    private String description;

    @Size(max = 255, message = ErrorMessage.SHOP_INVALID_ADDRESS)
    @JsonProperty("address")
    private String address;

    @Size(max = 100, message = ErrorMessage.SHOP_INVALID_PHONE)
    @JsonProperty("phone")
    private String phone;

    @Pattern(regexp = "^$|^[0-9][0-9-]{9,13}$", message = ErrorMessage.SHOP_INVALID_TAX_CODE)
    @JsonProperty("tax_code")
    private String taxCode;
}
