package com.thesis.backend.shared.entity;

import com.thesis.backend.entity.shop.Shop;

/** Đánh dấu bảng có cột mã sinh tự động (đơn hàng, sản phẩm, phiếu nhập), để CodeService dùng chung một hàm. */
public interface HasCode {
    String getCode();

    Shop getShop();
}
