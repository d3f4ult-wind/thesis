package com.thesis.backend.dto.excel.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.EExcelColumnType;

import lombok.*;

/** Mô tả một cột, để giao diện biết tiêu đề, kiểu dữ liệu và cột nào bắt buộc. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExcelColumnResponse {
    @JsonProperty("name")
    private String name;

    @JsonProperty("label")
    private String label;

    @JsonProperty("type")
    private EExcelColumnType type;

    @JsonProperty("required")
    private Boolean required;
}
