package com.thesis.backend.dto.sale.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.Getter;
import lombok.Setter;

/** Bộ lọc danh sách đơn: bộ lọc chung của mọi bảng (từ khoá, ngày, trang) cộng thêm hai ô riêng của đơn hàng. */
@Getter
@Setter
public class SaleOrderSearchRequest extends TableFilterRequest {
    /** Tìm đơn có món này. Ví dụ khách hỏi "lần trước tôi mua vòi sen ngày nào, bao nhiêu tiền". */
    @JsonProperty("product_keyword")
    private String productKeyword;

    /** true = chỉ lấy đơn còn nợ (chưa huỷ, đã trả ít hơn tổng đơn). */
    @JsonProperty("unpaid_only")
    private boolean unpaidOnly;
}
