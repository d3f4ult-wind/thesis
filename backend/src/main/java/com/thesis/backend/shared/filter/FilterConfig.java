package com.thesis.backend.shared.filter;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

/**
 * Mỗi danh sách khai báo một lần: lọc được những cột nào, ô tìm kiếm tìm ở cột nào, lọc ngày theo cột nào, mặc định xếp ra sao.
 *
 * Cột không có trong danh sách này thì bị từ chối, nên người dùng không tự ý lọc theo cột nhạy cảm được.
 */
public record FilterConfig(
                Map<String, FilterField> fields,
                List<String> keywordFields,
                String dateField,
                Sort defaultSort) {
}
