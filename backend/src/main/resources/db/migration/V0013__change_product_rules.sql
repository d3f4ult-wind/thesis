-- V0013 - Luật mới cho sản phẩm và danh mục

-- 1) Ngừng kinh doanh thay cho xoá hẳn: đơn cũ và sổ kho vẫn phải tra được món đó
ALTER TABLE product ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;

-- 2) Nhà phân phối của món hàng (không bắt buộc)
ALTER TABLE product ADD COLUMN supplier_id UUID;
ALTER TABLE product ADD CONSTRAINT fk_product_supplier
    FOREIGN KEY (supplier_id, shop_id) REFERENCES supplier(id, shop_id);
CREATE INDEX idx_product_supplier_id ON product(supplier_id);

-- 3) Mỗi món một đơn vị tính, không quy đổi (khách không cần quy đổi, quyết định D07).
--    Bảng product_unit có tỷ lệ "1 thùng = 24 cái" nhưng lúc bán không hề dùng tới, dễ làm người ta tưởng máy tự đổi.
ALTER TABLE product ADD COLUMN unit_name VARCHAR(50);
UPDATE product p SET unit_name = LEFT(u.name, 50) FROM product_unit u WHERE u.id = p.unit_id;
UPDATE product SET unit_name = 'cái' WHERE unit_name IS NULL OR BTRIM(unit_name) = '';
ALTER TABLE product ALTER COLUMN unit_name SET NOT NULL;
ALTER TABLE product ADD CONSTRAINT chk_product_unit_name CHECK (BTRIM(unit_name) <> '');
ALTER TABLE product DROP CONSTRAINT fk_product_unit;
ALTER TABLE product DROP COLUMN unit_id;
DROP TABLE product_unit;

-- 4) min_stock đổi nghĩa thành NGƯỠNG SẮP HẾT: chỉ để nhắc nhập hàng, không chặn bán (D17).
--    Bỏ "chặn khi vượt mức" và "tồn tối đa" vì khách không cần cảnh báo hàng đầy.
ALTER TABLE product DROP CONSTRAINT chk_product_stock_limit;
ALTER TABLE product DROP COLUMN validate_stock, DROP COLUMN max_stock;
ALTER TABLE product ALTER COLUMN min_stock TYPE NUMERIC(12, 2);
UPDATE product SET min_stock = 0 WHERE min_stock IS NULL OR min_stock < 0;
ALTER TABLE product ALTER COLUMN min_stock SET DEFAULT 0;
ALTER TABLE product ALTER COLUMN min_stock SET NOT NULL;
ALTER TABLE product ADD CONSTRAINT chk_product_min_stock CHECK (min_stock >= 0);

-- 5) Tên danh mục không được trùng trong một cửa hàng. Bản cũ cho trùng nên đánh số những cái trùng trước:
--    "Gạch ốp lát", "Gạch ốp lát" -> "Gạch ốp lát", "Gạch ốp lát (2)"
UPDATE product_category c
SET name = LEFT(BTRIM(c.name), 240) || ' (' || d.stt || ')'
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY shop_id, LOWER(BTRIM(name)) ORDER BY created_at, id) AS stt
      FROM product_category) d
WHERE d.id = c.id AND d.stt > 1;
CREATE UNIQUE INDEX uq_product_category_shop_name ON product_category(shop_id, LOWER(BTRIM(name)));
