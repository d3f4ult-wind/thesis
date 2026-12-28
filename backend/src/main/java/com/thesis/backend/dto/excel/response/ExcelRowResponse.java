package com.thesis.backend.dto.excel.response;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Một dòng Excel kèm lỗi của từng ô (chữ đỏ) và ghi chú của từng ô (tên món, tồn sẽ đổi thế nào). */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExcelRowResponse {
    @JsonProperty("row_number")
    private Integer rowNumber;

    @JsonProperty("values")
    private Map<String, String> values;

    @JsonProperty("errors")
    private Map<String, String> errors;

    @JsonProperty("notes")
    private Map<String, String> notes;
}
