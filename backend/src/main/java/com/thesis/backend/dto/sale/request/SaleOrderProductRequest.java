package com.thesis.backend.dto.sale.request;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

/**
 * Một dòng hàng mà giao diện gửi lên khi lưu đơn.
 *
 * Chỉ nhận: món nào, bao nhiêu, bán giá nào. Tên, mã, giá niêm yết, giá nhập đều do máy chủ tự đọc trong database,
 * vì số gửi từ trình duyệt thì ai cũng sửa được.
 *
 * Cú pháp: các dòng @... phía trên mỗi trường là luật kiểm tra. Sai luật nào thì trả về câu báo lỗi đó, chưa chạy tới
 * phần lưu đơn.
 */
@Data
public class SaleOrderProductRequest {
    @NotNull(message = ErrorMessage.SALE_ORDER_EMPTY_PRODUCT)
    @JsonProperty("product_id")
    private UUID productId;

    /** Tối đa 2 số lẻ. Gửi 2,555 thì báo lỗi, không tự cắt thành 2,55 vì cắt là sai tiền. */
    @NotNull(message = ErrorMessage.QUANTITY_INVALID)
    @DecimalMin(value = Limits.MIN_QUANTITY, message = ErrorMessage.QUANTITY_INVALID)
    @DecimalMax(value = Limits.MAX_QUANTITY, message = ErrorMessage.QUANTITY_INVALID)
    @Digits(integer = Limits.QUANTITY_INTEGER_DIGITS, fraction = Limits.QUANTITY_SCALE, message = ErrorMessage.QUANTITY_INVALID)
    @JsonProperty("product_quantity")
    private BigDecimal productQuantity;

    /**
     * Giá bán thật đang hiện trên màn hình. Luôn phải gửi, kể cả khi không sửa giá.
     * Lý do: chủ đổi giá niêm yết đúng lúc giỏ đang mở thì đơn vẫn lưu đúng số tiền khách đã thấy.
     */
    @NotNull(message = ErrorMessage.SALE_ORDER_INVALID_UNIT_PRICE)
    @PositiveOrZero(message = ErrorMessage.SALE_ORDER_INVALID_UNIT_PRICE)
    @Max(value = Limits.MAX_MONEY, message = ErrorMessage.SALE_ORDER_INVALID_UNIT_PRICE)
    @JsonProperty("product_unit_price")
    private Long productUnitPrice;
}
