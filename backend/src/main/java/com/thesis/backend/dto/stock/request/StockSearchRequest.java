package com.thesis.backend.dto.stock.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.Getter;
import lombok.Setter;

/** Yêu cầu xem tồn kho, thêm ô chọn "chỉ hiện hàng hết hoặc sắp hết". */
@Getter
@Setter
public class StockSearchRequest extends TableFilterRequest {
    /** true: chỉ lấy món đang kinh doanh, có theo dõi tồn, và tồn từ ngưỡng sắp hết trở xuống. */
    @JsonProperty("low_stock_only")
    private boolean lowStockOnly;
}
