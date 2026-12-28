package com.thesis.backend.shared.enums;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Vì sao tồn kho thay đổi. Mỗi dòng sổ kho có đúng một loại, nhờ vậy số lệch là tìm được lý do.
 *
 * Thêm loại mới thì phải sửa cả ràng buộc chk_stock_type trong database (bằng một file migration mới).
 */
@Getter
@RequiredArgsConstructor
public enum EStockType {
    OPENING(0, "Tồn ban đầu"),
    SALE(1, "Bán hàng"),
    SALE_CANCEL(2, "Hủy đơn"),
    RECEIPT(3, "Nhập hàng"),
    ADJUST(4, "Kiểm kê");

    @EnumeratedValue
    private final int value;
    private final String comment;
}
