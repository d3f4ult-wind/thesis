-- V0014 - Đơn hàng: tên khách, tiền khách trả, còn nợ, số lượng có phần lẻ
-- Đơn cũ không mất đồng nào: tổng tiền mỗi đơn trước và sau file này bằng nhau.

-- 1) Dòng hàng: số lượng tối đa 2 số lẻ (2,5 m² gạch), đơn giá bán thật, đơn vị, thành tiền
ALTER TABLE sale_order_product ALTER COLUMN product_quantity TYPE NUMERIC(12, 2);
ALTER TABLE sale_order_product
    ADD COLUMN product_unit_name   VARCHAR(50),
    ADD COLUMN product_unit_price  BIGINT,   -- giá bán thật. product_sale_price là giá niêm yết lúc bán
    ADD COLUMN line_total          BIGINT;   -- = làm tròn(đơn giá x số lượng)
UPDATE sale_order_product p
SET product_unit_name  = COALESCE((SELECT x.unit_name FROM product x WHERE x.id = p.product_id), 'cái'),
    product_unit_price = p.product_sale_price,
    line_total         = ROUND(p.product_sale_price * p.product_quantity);

-- 2) Bản cũ giảm giá theo từng dòng. Nay giảm trên cả đơn, nên cộng dồn phần giảm của các dòng lên đơn
UPDATE sale_order o
SET discount = o.discount + COALESCE((SELECT SUM(p.product_discount) FROM sale_order_product p
                                      WHERE p.sale_order_id = o.id), 0);
ALTER TABLE sale_order_product DROP COLUMN product_discount;

-- 3) Bản cũ cho giảm giá ÂM (đơn tự tăng tiền). Phần tăng đó chuyển thành một dòng "Phụ thu" để tổng tiền giữ nguyên
INSERT INTO sale_order_product (sale_order_id, product_code, product_name, product_sale_price, product_cost_price,
                                product_quantity, product_unit_name, product_unit_price, line_total, sort_order)
SELECT id, 'PHU_THU', 'Phụ thu (bản cũ)', -discount, 0, 1, 'lần', -discount, -discount, 9999
FROM sale_order WHERE discount < 0;
UPDATE sale_order SET discount = 0 WHERE discount < 0;

ALTER TABLE sale_order_product
    ALTER COLUMN product_unit_name  SET NOT NULL,
    ALTER COLUMN product_unit_price SET NOT NULL,
    ALTER COLUMN line_total         SET NOT NULL,
    ADD CONSTRAINT chk_sale_order_product_unit_price CHECK (product_unit_price >= 0),
    ADD CONSTRAINT chk_sale_order_product_line_total CHECK (line_total = ROUND(product_unit_price * product_quantity));

-- 4) Đơn hàng: khách, tiền, mã chống lưu trùng, thông tin huỷ
ALTER TABLE sale_order
    ADD COLUMN customer_name      VARCHAR(100),
    ADD COLUMN customer_phone     VARCHAR(20),
    ADD COLUMN payment_method     INTEGER      NOT NULL DEFAULT 0,   -- 0 tiền mặt, 1 chuyển khoản
    ADD COLUMN goods_total        BIGINT,                            -- tổng thành tiền các dòng
    ADD COLUMN total_amount       BIGINT,                            -- = tiền hàng - giảm giá. Đây là doanh thu của đơn
    ADD COLUMN paid_amount        BIGINT,                            -- tổng số khách ĐÃ trả tính tới giờ
    ADD COLUMN client_request_id  UUID,                              -- mã của giỏ hàng, bấm Lưu mấy lần cũng là mã này
    ADD COLUMN cancelled_at       TIMESTAMPTZ,
    ADD COLUMN cancel_reason      VARCHAR(255);

UPDATE sale_order o
SET goods_total = COALESCE((SELECT SUM(p.line_total) FROM sale_order_product p WHERE p.sale_order_id = o.id), 0);
UPDATE sale_order SET total_amount = goods_total - discount;
-- Bản cũ: trạng thái 1 nghĩa là "Đã thanh toán" nên coi như khách đã trả đủ
UPDATE sale_order SET paid_amount = CASE WHEN status = 1 THEN total_amount ELSE 0 END;
UPDATE sale_order SET cancelled_at = updated_at WHERE status = 2;

-- 5) Bỏ trạng thái "Chờ xác nhận" (0): khách không có bước quản lý duyệt đơn.
--    Đơn đang chờ thì chưa trừ kho, nên chuyển thành đã huỷ là khớp kho.
UPDATE sale_order
SET status = 2, cancelled_at = CURRENT_TIMESTAMP, cancel_reason = 'Đơn chờ xác nhận của bản cũ, chưa giao hàng'
WHERE status = 0;

-- 6) Database tự giữ luật về tiền: code có sai, hoặc có người sửa thẳng trong database, số sai vẫn không vào được sổ
ALTER TABLE sale_order
    ALTER COLUMN goods_total  SET NOT NULL,
    ALTER COLUMN total_amount SET NOT NULL,
    ALTER COLUMN paid_amount  SET NOT NULL,
    ALTER COLUMN status       SET DEFAULT 1,
    DROP CONSTRAINT chk_sale_order_status,
    ADD CONSTRAINT chk_sale_order_status         CHECK (status IN (1, 2)),   -- 1 hoàn thành, 2 đã huỷ
    ADD CONSTRAINT chk_sale_order_payment_method CHECK (payment_method IN (0, 1)),
    ADD CONSTRAINT chk_sale_order_discount       CHECK (discount BETWEEN 0 AND goods_total),
    ADD CONSTRAINT chk_sale_order_total          CHECK (total_amount = goods_total - discount),
    ADD CONSTRAINT chk_sale_order_paid           CHECK (paid_amount BETWEEN 0 AND total_amount),
    ADD CONSTRAINT chk_sale_order_cancelled      CHECK ((status = 2) = (cancelled_at IS NOT NULL)),
    ADD CONSTRAINT uq_sale_order_client_request  UNIQUE (shop_id, client_request_id);

-- Tìm nhanh "đơn còn nợ": chỉ đánh chỉ mục những đơn đang nợ nên rất nhỏ
CREATE INDEX idx_sale_order_unpaid ON sale_order(shop_id, created_at DESC)
    WHERE status = 1 AND paid_amount < total_amount;

-- 7) Đơn hàng là chứng từ: xoá cửa hàng không được kéo theo đơn (trước đây ON DELETE CASCADE là mất sạch)
ALTER TABLE sale_order DROP CONSTRAINT fk_sale_order_shop;
ALTER TABLE sale_order ADD CONSTRAINT fk_sale_order_shop FOREIGN KEY (shop_id) REFERENCES shop(id);
