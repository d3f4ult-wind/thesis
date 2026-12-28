package com.thesis.backend.dto.supplier.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Dữ liệu gửi lên khi thêm hoặc sửa nhà phân phối. Chỉ tên là bắt buộc. */
@Data
public class SupplierRequest {
    @NotBlank(message = ErrorMessage.NAME_EMPTY)
    @Size(max = 255, message = ErrorMessage.NAME_INVALID_SIZE)
    @JsonProperty("name")
    private String name;

    @Pattern(regexp = Limits.PHONE_REGEX, message = ErrorMessage.PHONE_INVALID)
    @JsonProperty("phone")
    private String phone;

    @Size(max = 255, message = ErrorMessage.SUPPLIER_INVALID_ADDRESS)
    @JsonProperty("address")
    private String address;

    @Size(max = 255, message = ErrorMessage.STOCK_INVALID_NOTE_SIZE)
    @JsonProperty("note")
    private String note;
}
