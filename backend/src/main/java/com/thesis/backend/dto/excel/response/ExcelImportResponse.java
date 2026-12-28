package com.thesis.backend.dto.excel.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Kết quả đọc file, kiểm tra hoặc lưu. Còn dòng lỗi thì importedCount = 0, chưa lưu gì. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExcelImportResponse {
    @JsonProperty("imported_count")
    private Integer importedCount;

    @JsonProperty("columns")
    private List<ExcelColumnResponse> columns;

    @JsonProperty("rows")
    private List<ExcelRowResponse> rows;
}
