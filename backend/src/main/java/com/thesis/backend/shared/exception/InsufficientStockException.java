package com.thesis.backend.shared.exception;

import com.thesis.backend.dto.order.response.StockShortage;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * LỖI "KHÔNG ĐỦ HÀNG" khi xác nhận đơn -> HTTP 409, code INSUFFICIENT_STOCK,
 * details = danh sách món thiếu (StockShortage).
 *
 * Frontend hiện bảng "Sản phẩm – Cần – Còn" và hỏi người bán:
 *   [Quay lại sửa đơn]  hoặc  [Vẫn bán] (gửi lại với allowNegativeStock = true).
 *
 * "extends ApiException": là một loại ApiException nên GlobalExceptionHandler tự xử lý, không cần viết thêm.
 */
public class InsufficientStockException extends ApiException {

    /** @param shortages các món bị thiếu */
    public InsufficientStockException(List<StockShortage> shortages) {
        super(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Không đủ hàng trong kho", shortages);
    }
}
