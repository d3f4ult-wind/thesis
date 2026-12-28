-- V0015 - Phiếu nhập hàng nhiều dòng, và biến bảng stock thành SỔ KHO chỉ được thêm dòng

-- 1) Phiếu nhập: một lần nhà phân phối giao hàng là một phiếu, có nhiều món, có giá nhập
CREATE TABLE stock_receipt (
    id                 UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id            UUID          NOT NULL,
    account_id         UUID          NOT NULL,   -- người lập phiếu
    supplier_id        UUID,                     -- được để trống: mua lẻ ngoài chợ thì không có nhà phân phối
    code               VARCHAR(64)   NOT NULL,   -- PN000001
    total_amount       BIGINT        NOT NULL,
    note               VARCHAR(255),
    client_request_id  UUID,                     -- mã của phiếu đang gõ, bấm Lưu mấy lần cũng một phiếu
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_stock_receipt_shop_code UNIQUE (shop_id, code),
    CONSTRAINT uq_stock_receipt_client_request UNIQUE (shop_id, client_request_id),
    CONSTRAINT fk_stock_receipt_shop FOREIGN KEY (shop_id) REFERENCES shop(id),
    CONSTRAINT fk_stock_receipt_account FOREIGN KEY (account_id) REFERENCES account(id),
    CONSTRAINT fk_stock_receipt_supplier FOREIGN KEY (supplier_id, shop_id) REFERENCES supplier(id, shop_id),
    CONSTRAINT chk_stock_receipt_total CHECK (total_amount >= 0)
);
CREATE INDEX idx_stock_receipt_shop_id_created_at ON stock_receipt(shop_id, created_at DESC);
CREATE INDEX idx_stock_receipt_account_id ON stock_receipt(account_id);
CREATE INDEX idx_stock_receipt_supplier_id ON stock_receipt(supplier_id);

CREATE TABLE stock_receipt_product (
    id                 UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    stock_receipt_id   UUID           NOT NULL,
    product_id         UUID           NOT NULL,
    product_code       VARCHAR(64)    NOT NULL,   -- bản chụp mã, tên, đơn vị lúc nhập: sau này đổi tên thì phiếu cũ vẫn đúng
    product_name       VARCHAR(255)   NOT NULL,
    product_unit_name  VARCHAR(50)    NOT NULL,
    quantity           NUMERIC(12, 2) NOT NULL,
    cost_price         BIGINT         NOT NULL,
    line_total         BIGINT         NOT NULL,
    sort_order         INTEGER        NOT NULL,

    CONSTRAINT uq_stock_receipt_product UNIQUE (stock_receipt_id, product_id),
    CONSTRAINT fk_stock_receipt_product_receipt FOREIGN KEY (stock_receipt_id) REFERENCES stock_receipt(id),
    CONSTRAINT fk_stock_receipt_product_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT chk_stock_receipt_product_quantity CHECK (quantity > 0),
    CONSTRAINT chk_stock_receipt_product_cost CHECK (cost_price >= 0),
    CONSTRAINT chk_stock_receipt_product_line_total CHECK (line_total = ROUND(cost_price * quantity))
);
CREATE INDEX idx_stock_receipt_product_product_id ON stock_receipt_product(product_id);

-- 2) Sổ kho: mỗi dòng có SỐ THỨ TỰ, LOẠI (vì sao tồn đổi) và TỒN SAU (còn lại bao nhiêu sau dòng đó)
ALTER TABLE stock ALTER COLUMN amount TYPE NUMERIC(12, 2);
ALTER TABLE stock
    ADD COLUMN seq               BIGINT,           -- số thứ tự dòng, để hai dòng ghi trong cùng một phần nghìn giây vẫn biết dòng nào trước
    ADD COLUMN type              INTEGER,          -- 0 tồn đầu, 1 bán, 2 huỷ đơn, 3 nhập hàng, 4 kiểm kê
    ADD COLUMN balance           NUMERIC(14, 2),   -- tồn sau dòng này
    ADD COLUMN stock_receipt_id  UUID;

-- Đoán loại cho các dòng cũ dựa vào đơn hàng và ghi chú mà bản cũ tự ghi
UPDATE stock
SET type = CASE
        WHEN sale_order_id IS NOT NULL AND amount < 0 THEN 1
        WHEN sale_order_id IS NOT NULL                THEN 2
        WHEN note = 'Tồn ban đầu'                     THEN 0
        WHEN note = 'Điều chỉnh kho' OR amount < 0    THEN 4
        ELSE 3
    END;
-- Tồn sau = cộng dồn từ dòng đầu tới dòng này của cùng một sản phẩm
UPDATE stock s
SET balance = d.ton_sau, seq = d.thu_tu
FROM (
    SELECT id,
        SUM(amount) OVER (PARTITION BY product_id ORDER BY created_at, id) AS ton_sau,
        ROW_NUMBER() OVER (ORDER BY created_at, id) AS thu_tu
    FROM stock
) d
WHERE d.id = s.id;

-- Từ giờ database tự đánh số tiếp, code không gửi số này lên được
ALTER TABLE stock ALTER COLUMN seq SET NOT NULL;
ALTER TABLE stock ALTER COLUMN seq ADD GENERATED ALWAYS AS IDENTITY;
SELECT setval(pg_get_serial_sequence('stock', 'seq'), COALESCE(MAX(seq), 0) + 1, FALSE) FROM stock;

ALTER TABLE stock
    ALTER COLUMN type SET NOT NULL,
    ALTER COLUMN balance SET NOT NULL,
    ADD CONSTRAINT fk_stock_stock_receipt FOREIGN KEY (stock_receipt_id) REFERENCES stock_receipt(id),
    -- Loại nào thì dấu nấy: bán chỉ được trừ, huỷ đơn và nhập hàng chỉ được cộng
    ADD CONSTRAINT chk_stock_type CHECK (
        (type = 0)
        OR (type = 1 AND amount < 0 AND sale_order_id IS NOT NULL)
        OR (type = 2 AND amount > 0 AND sale_order_id IS NOT NULL)
        OR (type = 3 AND amount > 0)
        OR (type = 4)),
    -- Xoá cửa hàng, sản phẩm, đơn hàng không được kéo theo sổ kho
    DROP CONSTRAINT fk_stock_shop,
    DROP CONSTRAINT fk_stock_product,
    DROP CONSTRAINT fk_stock_sale_order;
ALTER TABLE stock
    ADD CONSTRAINT fk_stock_shop FOREIGN KEY (shop_id) REFERENCES shop(id),
    ADD CONSTRAINT fk_stock_product FOREIGN KEY (product_id, shop_id) REFERENCES product(id, shop_id),
    ADD CONSTRAINT fk_stock_sale_order FOREIGN KEY (sale_order_id) REFERENCES sale_order(id);
CREATE INDEX idx_stock_stock_receipt_id ON stock(stock_receipt_id);
CREATE UNIQUE INDEX uq_stock_seq ON stock(seq);

-- Mỗi đơn chỉ được trừ kho MỘT lần và hoàn kho MỘT lần cho mỗi sản phẩm.
-- Dù code có lỗi làm chạy hai lần thì database cũng từ chối lần thứ hai.
CREATE UNIQUE INDEX uq_stock_sale_order_product_type ON stock(sale_order_id, product_id, type)
    WHERE sale_order_id IS NOT NULL;

-- 3) Khoá sổ: sửa hay xoá dòng cũ đều bị database từ chối, kể cả khi gõ SQL tay
CREATE FUNCTION f_append_only() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Bảng % chỉ được thêm dòng, không được sửa hay xoá', TG_TABLE_NAME;
END;
$$;
CREATE TRIGGER trg_stock_append_only BEFORE UPDATE OR DELETE ON stock
    FOR EACH ROW EXECUTE FUNCTION f_append_only();
CREATE TRIGGER trg_stock_no_truncate BEFORE TRUNCATE ON stock
    FOR EACH STATEMENT EXECUTE FUNCTION f_append_only();
