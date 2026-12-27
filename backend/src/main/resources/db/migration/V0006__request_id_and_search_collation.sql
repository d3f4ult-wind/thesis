-- =====================================================================
-- V0006 – SỬA SAU ĐỢT RÀ SOÁT 25/12/2026 (xem design/NHAT_KY_SUA_LOI.md, lỗi số 2 và số 6)
--
-- Nhắc lại quy tắc của Flyway: file đã chạy (V0001–V0005) thì KHÔNG được sửa nữa. Muốn đổi bảng thì thêm file mới
-- có số lớn hơn – chính là file này. Dữ liệu cũ giữ nguyên, không dòng nào bị xoá.
-- =====================================================================

-- ---------- 1. MÃ LẦN BẤM LƯU (chống lưu trùng khi mất mạng) ----------
-- Chuyện gì xảy ra nếu không có cột này: người bán bấm "Lưu", máy chủ lưu xong đơn nhưng mạng đứt trước khi điện thoại
-- nhận được trả lời. Màn hình báo lỗi, người bán bấm lại -> thành HAI đơn, kho bị trừ HAI lần.
-- Cách làm: mỗi giỏ hàng tự sinh một mã ngẫu nhiên (36 ký tự, dạng UUID) và gửi kèm khi lưu. Bấm lại thì vẫn là mã cũ,
-- máy chủ tìm thấy đơn đã có mã đó -> trả lại đơn cũ, không tạo đơn mới (OrderService.create, bước 0).
-- NULL được phép: đơn cũ (trước 25/12/2026) không có mã. UNIQUE trong MySQL cho phép nhiều dòng cùng NULL.
-- UNIQUE là lớp chặn cuối: hai yêu cầu cùng mã chạy đúng cùng một lúc thì chỉ một cái lưu được.
ALTER TABLE sales_order
    ADD COLUMN client_request_id VARCHAR(36) NULL,
    ADD CONSTRAINT uk_sales_order_client_request UNIQUE (client_request_id);

-- Phiếu nhập hàng cũng gặp đúng tình huống trên (bấm lại -> cộng kho hai lần) nên thêm cột giống hệt.
ALTER TABLE stock_receipt
    ADD COLUMN client_request_id VARCHAR(36) NULL,
    ADD CONSTRAINT uk_stock_receipt_client_request UNIQUE (client_request_id);

-- ---------- 2. TÌM KHÔNG DẤU CẢ CHỮ "Đ" ----------
-- "Collation" = bộ quy tắc so sánh chữ của một cột. Bộ cũ utf8mb4_unicode_ci coi "ong" = "ống" nhưng lại coi "d" KHÁC "đ",
-- nên gõ "dien", "den led", "dieu hoa" không ra hàng nào (thử thật trên MySQL 8.0.46).
-- Bộ mới utf8mb4_0900_ai_ci (có sẵn từ MySQL 8.0): ai = không phân biệt dấu, ci = không phân biệt HOA/thường, và "d" = "đ".
-- MODIFY phải ghi lại đủ kiểu + NOT NULL như cũ, thiếu là mất ràng buộc.
ALTER TABLE product
    MODIFY name VARCHAR(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
    MODIFY code VARCHAR(50)  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL;
