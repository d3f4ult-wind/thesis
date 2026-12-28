package com.thesis.backend.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Khách trả tới đâu rồi: chưa trả, còn nợ, đã đủ (câu phỏng vấn số 11).
 *
 * KHÔNG lưu vào database. Máy tính từ hai con số "đã trả" và "tổng đơn" mỗi khi cần.
 * Lý do: nếu lưu riêng thì có ngày sổ ghi "Đã trả đủ" mà tiền thì còn thiếu, không biết tin cái nào.
 */
@Getter
@RequiredArgsConstructor
public enum EPaymentStatus {
    UNPAID("Chưa trả"),
    PARTIAL("Còn nợ"),
    PAID("Đã trả đủ");

    private final String comment;

    /**
     * Suy ra tình trạng thanh toán. Ví dụ: đơn 1.390.000, đã trả 1.000.000 -> PARTIAL.
     *
     * Thứ tự kiểm tra có ý nghĩa: đơn 0 đồng (biếu khách) thì đã trả 0 >= tổng 0, tính là đã đủ, không phải chưa trả.
     */
    public static EPaymentStatus of(long paidAmount, long totalAmount) {
        if (paidAmount >= totalAmount) {
            return PAID;
        }
        return paidAmount == 0 ? UNPAID : PARTIAL;
    }
}
