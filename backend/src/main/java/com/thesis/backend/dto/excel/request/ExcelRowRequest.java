package com.thesis.backend.dto.excel.request;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExcelRowRequest {
    @NotNull(message = ErrorMessage.EXCEL_INVALID_ROW)
    @JsonProperty("row_number")
    private Integer rowNumber;

    @NotNull(message = ErrorMessage.EXCEL_INVALID_ROW)
    @JsonProperty("values")
    private Map<String, String> values;

    @JsonProperty("image_url")
    private String imageUrl;
}
