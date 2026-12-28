package com.thesis.backend.dto.stock.request;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Dữ liệu gửi lên khi lưu một phiếu nhập hàng. */
@Data
public class StockReceiptCreateRequest {
    /** Không bắt buộc: mua lẻ ngoài chợ thì không có nhà phân phối. */
    @JsonProperty("supplier_id")
    private UUID supplierId;

    @NotEmpty(message = ErrorMessage.STOCK_RECEIPT_EMPTY_PRODUCTS)
    @Size(max = Limits.MAX_LINES, message = ErrorMessage.TOO_MANY_LINES)
    @JsonProperty("products")
    private List<@NotNull(message = ErrorMessage.STOCK_EMPTY_PRODUCT) @Valid StockReceiptProductRequest> products;

    @Size(max = 255, message = ErrorMessage.STOCK_INVALID_NOTE_SIZE)
    @JsonProperty("note")
    private String note;

    /** Mã của phiếu đang gõ, giống mã giỏ hàng: bấm Lưu mấy lần cũng chỉ ra một phiếu. */
    @NotNull(message = ErrorMessage.EMPTY_CLIENT_REQUEST_ID)
    @JsonProperty("client_request_id")
    private UUID clientRequestId;

    /** true (mặc định): giá nhập của sản phẩm đổi theo phiếu này. false: hàng khuyến mãi, giá lần này không phải giá thường. */
    @JsonProperty("update_cost_price")
    private boolean updateCostPrice = true;
}
