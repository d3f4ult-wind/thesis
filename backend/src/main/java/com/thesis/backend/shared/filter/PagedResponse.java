package com.thesis.backend.shared.filter;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một trang của danh sách dài, kèm tổng số dòng để giao diện vẽ nút chuyển trang. */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PagedResponse<T> {
    @JsonProperty("items")
    private List<T> items;

    @JsonProperty("total_items")
    private long totalItems;

    @JsonProperty("page_index")
    private int pageIndex;

    @JsonProperty("page_size")
    private int pageSize;

    public static <E, T> PagedResponse<T> of(Page<E> page, Function<List<E>, List<T>> mapper) {
        return new PagedResponse<>(
                mapper.apply(page.getContent()),
                page.getTotalElements(),
                page.getNumber() + 1,
                page.getSize());
    }
}
