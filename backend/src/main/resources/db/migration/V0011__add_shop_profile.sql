-- V0011 - Thông tin cửa hàng để in lên hoá đơn và sổ doanh thu S1a-HKD
-- Tất cả đều được để trống: chỗ nào trống thì bản in hiện dòng chấm để ghi tay.
ALTER TABLE shop
    ADD COLUMN description  VARCHAR(500),   -- dòng ngành hàng dưới tên quán, ví dụ "Gạch ốp lát - Thiết bị vệ sinh"
    ADD COLUMN address      VARCHAR(255),
    ADD COLUMN phone        VARCHAR(100),   -- quán thường in hai, ba số trên một dòng nên để dài
    ADD COLUMN tax_code     VARCHAR(20);
