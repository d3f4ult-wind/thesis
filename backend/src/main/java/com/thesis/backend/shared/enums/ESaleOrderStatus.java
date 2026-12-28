package com.thesis.backend.shared.enums;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Trạng thái đơn hàng. Chỉ có hai: đã bán xong, hoặc đã huỷ.
 *
 * Không có "Chờ xác nhận": giỏ đang làm dở nằm ở trình duyệt, bấm Lưu mới thành đơn và trừ kho ngay.
 * Khách trả đủ hay còn nợ là chuyện khác, xem EPaymentStatus.
 *
 * Cú pháp: @EnumeratedValue báo JPA lưu con số "value" vào database, không lưu thứ tự khai báo.
 * Nhờ vậy sau này chèn thêm trạng thái vào giữa cũng không làm sai dữ liệu cũ.
 */
@Getter
@RequiredArgsConstructor
public enum ESaleOrderStatus {
    COMPLETED(1, "Hoàn thành"),
    CANCELLED(2, "Đã hủy");

    @EnumeratedValue
    private final int value;
    private final String comment;
}
