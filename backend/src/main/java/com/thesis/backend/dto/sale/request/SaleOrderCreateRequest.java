package com.thesis.backend.dto.sale.request;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;
import com.thesis.backend.shared.enums.EPaymentMethod;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Dữ liệu gửi lên khi bấm "Lưu đơn".
 *
 * Không có ngày tạo đơn và không có người bán: giờ lấy theo máy chủ, người bán lấy theo người đang đăng nhập.
 * Cho giao diện gửi hai thứ đó nghĩa là cho phép ghi lùi ngày và ghi tên người khác.
 */
@Data
public class SaleOrderCreateRequest {
    @NotEmpty(message = ErrorMessage.SALE_ORDER_EMPTY_PRODUCTS)
    @Size(max = Limits.MAX_LINES, message = ErrorMessage.TOO_MANY_LINES)
    @JsonProperty("products")
    private List<@NotNull(message = ErrorMessage.SALE_ORDER_EMPTY_PRODUCT) @Valid SaleOrderProductRequest> products;

    /** Giảm giá trên cả đơn. Không gửi = không giảm. Số âm bị từ chối. */
    @PositiveOrZero(message = ErrorMessage.SALE_ORDER_INVALID_DISCOUNT)
    @Max(value = Limits.MAX_DOCUMENT_TOTAL, message = ErrorMessage.SALE_ORDER_INVALID_DISCOUNT)
    @JsonProperty("discount")
    private Long discount;

    @NotNull(message = ErrorMessage.SALE_ORDER_EMPTY_PAYMENT_METHOD)
    @JsonProperty("payment_method")
    private EPaymentMethod paymentMethod;

    /**
     * Khách trả bao nhiêu. Bắt buộc phải gửi, trả 0 đồng thì gửi số 0.
     * Lý do: để trống mà tự hiểu là "trả đủ" thì có ngày khoản nợ biến khỏi sổ.
     */
    @NotNull(message = ErrorMessage.SALE_ORDER_EMPTY_PAID_AMOUNT)
    @PositiveOrZero(message = ErrorMessage.SALE_ORDER_INVALID_PAID_AMOUNT)
    @JsonProperty("paid_amount")
    private Long paidAmount;

    @Size(max = 100, message = ErrorMessage.SALE_ORDER_INVALID_CUSTOMER_NAME)
    @JsonProperty("customer_name")
    private String customerName;

    @Pattern(regexp = Limits.PHONE_REGEX, message = ErrorMessage.PHONE_INVALID)
    @JsonProperty("customer_phone")
    private String customerPhone;

    @Size(max = 255, message = ErrorMessage.SALE_ORDER_INVALID_NOTE_SIZE)
    @JsonProperty("note")
    private String note;

    /** Mã ngẫu nhiên của giỏ hàng, giao diện tự sinh. Gửi lại cùng mã thì nhận lại đơn cũ, không ra đơn mới. */
    @NotNull(message = ErrorMessage.EMPTY_CLIENT_REQUEST_ID)
    @JsonProperty("client_request_id")
    private UUID clientRequestId;

    /** true = người bán đã xem danh sách món thiếu và bấm "Vẫn bán" (hàng có thật trên kệ, sổ ghi lệch). */
    @JsonProperty("allow_negative_stock")
    private boolean allowNegativeStock;
}
