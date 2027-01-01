package com.thesis.backend.dto.excel.response;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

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

    @JsonProperty("image_url")
    private String imageUrl;
}
