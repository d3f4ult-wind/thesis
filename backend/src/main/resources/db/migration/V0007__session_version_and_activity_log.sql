-- =====================================================================
-- V0007 – BẢO MẬT ĐĂNG NHẬP + NHẬT KÝ THAO TÁC (25/12/2026, xem design/NHAT_KY_SUA_LOI.md phần 2)
-- Chỉ THÊM một cột và một bảng, không sửa dòng dữ liệu nào đã có.
-- =====================================================================

-- ---------- 1. SỐ PHIÊN BẢN ĐĂNG NHẬP ----------
-- Vấn đề cũ: đổi mật khẩu xong, điện thoại khác (hoặc kẻ lấy được phiên cũ) vẫn dùng tiếp được tới 7 ngày.
-- Cách làm: mỗi tài khoản có một con số. Con số này được ghi vào token lúc đăng nhập. Đổi mật khẩu / đổi PIN / bị khoá
-- thì con số tăng thêm 1 -> mọi token cũ mang số cũ, không khớp nữa -> bị từ chối (middleware/JwtAuthFilter).
ALTER TABLE account
    ADD COLUMN session_version INT NOT NULL DEFAULT 0;

-- ---------- 2. NHẬT KÝ THAO TÁC: ai, lúc nào, làm gì ----------
-- Trả lời câu "ai đã sửa số tiền của đơn này?". Trước đây CSDL chỉ lưu người BÁN; người thu nợ, huỷ đơn, kiểm kê, nhập hàng,
-- đổi giá đều không được ghi lại.
-- Bảng này CHỈ GHI THÊM: ứng dụng không có chức năng nào sửa hoặc xoá dòng nhật ký.
CREATE TABLE activity_log (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(3)  NOT NULL,
    -- Người làm. NULL = chưa đăng nhập (ví dụ có người dò mật khẩu ở trang đăng nhập).
    account_id CHAR(36)     NULL,
    -- Tên của người đó LÚC làm, chép lại một bản: sau này đổi tên thì nhật ký cũ vẫn đúng.
    actor_name VARCHAR(50)  NOT NULL,
    -- Việc đã làm, tên hằng trong entity/activity/ActivityAction, ví dụ PAYMENT_COLLECT (thu thêm tiền).
    action     VARCHAR(30)  NOT NULL,
    -- Làm trên cái gì: loại (SALES_ORDER, PRODUCT...), id, và tên cho người đọc ("HD261225-00146", "Ấm siêu tốc 1.7L").
    ref_type   VARCHAR(30)  NULL,
    ref_id     VARCHAR(36)  NULL,
    ref_label  VARCHAR(200) NULL,
    -- Chi tiết bằng tiếng Việt, ví dụ "Khách đã trả 200.000 đ → 300.000 đ".
    detail     VARCHAR(500) NULL,
    -- Địa chỉ mạng của máy đã bấm. 45 ký tự là đủ cho địa chỉ IPv6 dài nhất.
    ip_address VARCHAR(45)  NULL,
    CONSTRAINT fk_activity_log_account FOREIGN KEY (account_id) REFERENCES account (id),
    INDEX idx_activity_log_time (created_at),
    INDEX idx_activity_log_ref (ref_type, ref_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
