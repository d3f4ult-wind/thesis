-- V0012 - Nhà phân phối (khách xác nhận cần quản lý ở câu phỏng vấn số 15)
CREATE TABLE supplier (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id     UUID          NOT NULL,
    name        VARCHAR(255)  NOT NULL,
    phone       VARCHAR(20),
    address     VARCHAR(255),
    note        VARCHAR(255),
    is_active   BOOLEAN       NOT NULL DEFAULT TRUE,   -- FALSE = ngừng hợp tác. Không xoá hẳn vì phiếu nhập cũ còn trỏ tới
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Cặp (id, shop_id) để bảng khác nối tới đúng nhà phân phối CỦA CÙNG cửa hàng, không nối nhầm sang cửa hàng khác
    CONSTRAINT uq_supplier_id_shop UNIQUE (id, shop_id),
    CONSTRAINT fk_supplier_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT chk_supplier_name CHECK (BTRIM(name) <> '')
);

-- Không trùng tên giữa các nhà ĐANG hợp tác. Nhà đã ngừng thì được trùng (sau này hợp tác lại dưới tên cũ).
CREATE UNIQUE INDEX uq_supplier_shop_name ON supplier(shop_id, LOWER(name)) WHERE is_active;
