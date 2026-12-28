-- V0016 - Nhật ký thao tác: thêm nhật ký tài khoản, và không ai xoá được

ALTER TABLE action_history ALTER COLUMN shop_id DROP NOT NULL;   -- việc về tài khoản thì không thuộc cửa hàng nào
ALTER TABLE action_history ADD COLUMN account_name VARCHAR(100);  -- tên người làm LÚC ĐÓ, sau này đổi tên thì dòng cũ giữ nguyên
ALTER TABLE action_history ADD COLUMN reference_id UUID;          -- đơn hàng / sản phẩm / phiếu nhập / tài khoản mà dòng này nói tới
UPDATE action_history h SET account_name = a.name FROM account a WHERE a.id = h.account_id;
ALTER TABLE action_history ALTER COLUMN account_name SET NOT NULL;
CREATE INDEX idx_action_history_reference_id ON action_history(reference_id, created_at DESC);

ALTER TABLE action_history DROP CONSTRAINT fk_action_history_shop;
ALTER TABLE action_history ADD CONSTRAINT fk_action_history_shop
    FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE SET NULL;

-- Riêng nhật ký cho phép đúng một kiểu sửa: cửa hàng tạo nhầm (chưa có dữ liệu) bị xoá thì shop_id về NULL.
-- Nhờ vậy dòng "đã tạo / đã xoá cửa hàng X" vẫn còn cho quản trị viên xem.
CREATE FUNCTION f_action_history_append_only() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'UPDATE' AND OLD.shop_id IS NOT NULL AND NEW.shop_id IS NULL
        AND (NEW.id, NEW.account_id, NEW.account_name, NEW.type, NEW.action, NEW.detail, NEW.created_at)
          = (OLD.id, OLD.account_id, OLD.account_name, OLD.type, OLD.action, OLD.detail, OLD.created_at) THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'Nhật ký thao tác chỉ được thêm dòng, không được sửa hay xoá';
END;
$$;
CREATE TRIGGER trg_action_history_append_only BEFORE UPDATE OR DELETE ON action_history
    FOR EACH ROW EXECUTE FUNCTION f_action_history_append_only();
CREATE TRIGGER trg_action_history_no_truncate BEFORE TRUNCATE ON action_history
    FOR EACH STATEMENT EXECUTE FUNCTION f_append_only();
