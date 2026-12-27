-- =====================================================================
-- V0008 – CSDL TỰ KIỂM TRA SỐ TIỀN (25/12/2026, xem design/NHAT_KY_SUA_LOI.md phần 2)
--
-- Các quy tắc này trước đây chỉ có trong code Java (OrderService). Đặt thêm ở CSDL làm lớp chặn cuối: sau này code có lỗi,
-- hoặc ai đó mở MySQL sửa tay, thì câu lệnh ghi số sai bị MySQL từ chối.
-- CHECK (điều kiện): mỗi lần thêm / sửa một dòng, MySQL tính điều kiện; sai thì báo lỗi và không ghi.
--
-- Chỉ thêm quy tắc, không sửa dòng dữ liệu nào. Nếu file này báo lỗi lúc khởi động nghĩa là trong CSDL đang có dòng vi phạm;
-- tìm dòng đó bằng câu:   SELECT * FROM sales_order WHERE paid_amount > total_amount OR total_amount <> subtotal - discount_amount;
-- =====================================================================

ALTER TABLE sales_order
    -- Tổng phải trả = tiền hàng − giảm giá
    ADD CONSTRAINT ck_sales_order_total CHECK (total_amount = subtotal - discount_amount),
    -- Khách không thể trả nhiều hơn tổng đơn
    ADD CONSTRAINT ck_sales_order_paid CHECK (paid_amount <= total_amount),
    -- Trạng thái thanh toán phải khớp với số tiền: trả đủ / chưa trả đồng nào / trả một phần
    ADD CONSTRAINT ck_sales_order_status_matches_paid CHECK (
        (payment_status = 'PAID' AND paid_amount = total_amount)
        OR (payment_status = 'UNPAID' AND paid_amount = 0 AND total_amount > 0)
        OR (payment_status = 'PARTIAL' AND paid_amount > 0 AND paid_amount < total_amount));

-- Thành tiền mỗi món = đơn giá × số lượng, làm tròn tới đồng (ROUND của MySQL làm tròn .5 lên, giống Money.round trong Java)
ALTER TABLE sales_order_item
    ADD CONSTRAINT ck_order_item_line_total CHECK (line_total = ROUND(unit_price * quantity, 0));

ALTER TABLE stock_receipt_item
    ADD CONSTRAINT ck_receipt_item_line_total CHECK (line_total = ROUND(cost_price * quantity, 0));

-- Một dòng sổ kho mà không đổi số lượng thì không có nghĩa gì
ALTER TABLE stock_movement
    ADD CONSTRAINT ck_stock_movement_not_zero CHECK (quantity_change <> 0);
