package com.thesis.backend.shared.filter;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

public record FilterConfig(
                Map<String, FilterField> fields,
                List<String> keywordFields,
                String dateField,
                Sort defaultSort) {
}
