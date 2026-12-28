-- =====================================================================================================
-- DỮ LIỆU MẪU cho bản ở nhánh main (PostgreSQL)
-- =====================================================================================================
-- File này dựng một CỬA HÀNG GIẢ có khoảng 6 tháng bán hàng, tính lùi từ hôm nay, để bấm thử mọi trang.
-- Tên người, số điện thoại, nhà phân phối, giá tiền đều là BỊA để thử.
--
-- CHẠY THẾ NÀO: bấm đúp file nap-du-lieu-mau.cmd nằm cạnh file này. Máy không cần cài PostgreSQL,
-- vì PostgreSQL đã nằm sẵn trong hộp Docker tên "postgres".
--
-- ĐĂNG NHẬP SAU KHI NẠP, mật khẩu chung là  quanmau2026
--     Số điện thoại | Tên         | Vai trò    | Mã PIN để đổi người
--     0900000001    | Bố          | Chủ        | 2580
--     0900000002    | Mẹ          | Chủ        | 1368
--     0900000003    | Con gái     | Chủ        | 7913
--     0900000004    | Nhân viên A | Nhân viên  | 4826
--
-- CẢNH BÁO: ai đọc file này cũng biết mật khẩu ở trên. KHÔNG nạp vào máy quán đang bán thật.
-- XOÁ ĐI: "docker compose down -v" xoá sạch MỌI dữ liệu trong app rồi "docker compose up -d" để bắt đầu lại.
--         Sổ kho bị khoá không cho xoá dòng, nên không có cách xoá riêng cửa hàng mẫu.
--
-- Vì sao doanh thu mẫu dưới 1 tỷ đồng một năm: quán kê khai theo sổ S1a-HKD, sổ này chỉ dành cho hộ dưới mức đó.
-- =====================================================================================================

SET client_encoding = 'UTF8';               -- file viết bằng UTF-8, nói trước để chữ có dấu không bị hỏng
SET TIME ZONE 'Asia/Ho_Chi_Minh';           -- mọi giờ ở dưới là giờ Việt Nam
SET client_min_messages = warning;

-- BEGIN ... COMMIT: tất cả hoặc không gì cả. Hỏng ở dòng nào thì database quay về y như trước khi chạy.
BEGIN;

-- -----------------------------------------------------------------------------------------------------
-- BƯỚC 1. Đã nạp rồi thì dừng, để không ra hai cửa hàng mẫu
-- -----------------------------------------------------------------------------------------------------
-- DO $$ ... $$: chạy một đoạn chương trình ngắn ngay trong SQL. $$ là dấu mở và đóng, thay cho dấu nháy.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM account WHERE phone IN ('0900000001', '0900000002', '0900000003', '0900000004')) THEN
        RAISE EXCEPTION 'Không nạp, không có gì bị thay đổi. Số từ 0900000001 tới 0900000004 đã có tài khoản: hoặc dữ liệu mẫu nạp rồi, hoặc bạn đã tự tạo tài khoản bằng số đó.';
    END IF;
END $$;

-- -----------------------------------------------------------------------------------------------------
-- BƯỚC 2. Bảng nháp. TEMP: chỉ phiên này thấy. ON COMMIT DROP: chạy xong tự biến mất
-- -----------------------------------------------------------------------------------------------------
CREATE TEMP TABLE mau_nguoi (
    stt INT, id UUID DEFAULT gen_random_uuid(), ten TEXT, sdt TEXT, vai_tro TEXT,
    hay_ban NUMERIC,                        -- đứng quầy nhiều hay ít: số lớn hơn thì được ghi tên vào nhiều đơn hơn
    mk TEXT, pin TEXT                       -- đã băm bằng BCrypt, giống cách app cất mật khẩu
) ON COMMIT DROP;

-- vai_tro '11' = Chủ (số 1 đầu: làm chủ, số 1 sau: được bán), '01' = Nhân viên (chỉ được bán)
INSERT INTO mau_nguoi (stt, ten, sdt, vai_tro, hay_ban, mk, pin) VALUES
    (1, 'Bố',          '0900000001', '11', 2, '$2a$12$guIyRiO4wPNSS/3nD18IgOlvd5vP1EKEzHr.ZM9N5WZgcEC8qQcmC', '$2a$12$oobye8aDC0D5U.oquSvSSeY.tWoy326l3vTGCXJKv3gFOVDsf76ca'),
    (2, 'Mẹ',          '0900000002', '11', 4, '$2a$12$Ry2dKX5B.V0NqjmLmbKZL.Rr1SIhFoC/MAnUmCD5zNSH/BxA752n.', '$2a$12$ofoXfsTjg34GzZjxWnhkouXHXPRPqUgZFx5SbjcEV68G4Vd.OdcgG'),
    (3, 'Con gái',     '0900000003', '11', 3, '$2a$12$vKMsGcIbheXEfLF.hyVDUuMLOq6T0od3J585yL24iGMFdYrDnkBXu', '$2a$12$W6.PNHzjlAUWIHZY64vn9.WsWH9eGjLkQn5Z87og39Bi4INEZDj2y'),
    (4, 'Nhân viên A', '0900000004', '01', 1, '$2a$12$jGRO3ZNK2EyByxdynJgSduhAewxT6ebIVY0VP.cK1ZwmEgPaRKJlC', '$2a$12$gjGyvNdaIwKXx6SyW8ZzouZmCI9sVcpWdgnVXvka7iSz8RE3PnKaq');

CREATE TEMP TABLE mau_nhom (stt INT, id UUID DEFAULT gen_random_uuid(), ten TEXT) ON COMMIT DROP;
INSERT INTO mau_nhom (stt, ten) VALUES
    (1, 'Điện nước'), (2, 'Lọc nước'), (3, 'Bếp từ'), (4, 'Điện lạnh'), (5, 'Điện gia dụng'),
    (6, 'Thiết bị vệ sinh'), (7, 'Gạch ốp lát');

CREATE TEMP TABLE mau_npp (stt INT, id UUID DEFAULT gen_random_uuid(), ten TEXT, sdt TEXT, dia_chi TEXT) ON COMMIT DROP;
INSERT INTO mau_npp (stt, ten, sdt, dia_chi) VALUES
    (1, 'NPP Điện nước A (mẫu)',        '0900000011', 'Hà Nội'),
    (2, 'NPP Thiết bị vệ sinh B (mẫu)', '0900000012', 'Hà Nội'),
    (3, 'NPP Gạch ốp lát C (mẫu)',      '0900000013', 'Hưng Yên'),
    (4, 'NPP Điện máy D (mẫu)',         '0900000014', 'Hà Nội'),
    (5, 'NPP Lọc nước E (mẫu)',         '0900000015', 'Bắc Ninh');

-- Khách quen. la_tho = thợ hoặc chủ thầu, hay lấy hàng trước trả tiền sau
CREATE TEMP TABLE mau_khach (ten TEXT, sdt TEXT, la_tho BOOLEAN, hay_mua NUMERIC) ON COMMIT DROP;
INSERT INTO mau_khach (ten, sdt, la_tho, hay_mua) VALUES
    ('Anh Hùng (thợ nước)', '0900000101', TRUE,  6), ('Anh Dũng (thầu xây)',  '0900000102', TRUE,  5),
    ('Anh Toàn (thợ điện)', '0900000103', TRUE,  5), ('Chú Bình (thợ ốp lát)', '0900000104', TRUE, 4),
    ('Chị Hoa',             '0900000105', FALSE, 2), ('Bác Thắng',            '0900000106', FALSE, 2),
    ('Cô Lan',              '0900000107', FALSE, 2), ('Anh Tuấn',             '0900000108', FALSE, 2),
    ('Chị Mai',             '0900000109', FALSE, 1), ('Bác Sơn',              '0900000110', FALSE, 1),
    ('Anh Quang',           '0900000111', FALSE, 1), ('Chị Thu',              '0900000112', FALSE, 1),
    ('Cô Nhung',            '0900000113', FALSE, 1), ('Anh Đức',              '0900000114', FALSE, 1),
    ('Chị Hạnh',            '0900000115', FALSE, 1), ('Bác Phúc',             '0900000116', FALSE, 1),
    ('Trường mầm non xã',   '0900000117', FALSE, 1), ('Quán cơm chị Oanh',    '0900000118', FALSE, 1);

-- Hàng hoá. Mỗi dòng đọc như sau:
--   stt      số thứ tự, cũng là số trong mã: 1 -> SP000001
--   goc      số thứ tự của sản phẩm gốc, chỉ biến thể mới có. gia_tri là giá trị của biến thể, ví dụ 'Kem'
--   nhom,npp thuộc nhóm hàng nào, lấy của nhà phân phối nào (xem hai bảng ở trên)
--   ton      tồn ban đầu; nguong = ngưỡng sắp hết
--   hay_ban  dễ bán cỡ nào, số lớn hơn thì hay có trong đơn hơn
--   sl_min, sl_max, buoc   một đơn thường mua từ mấy tới mấy, và mua chẵn (1) hay nửa cái một (0,5 m²)
--   lo_nhap  mỗi lần nhập về bao nhiêu
--   ngung_ban, ngung_nhap  bao nhiêu ngày gần đây không ai mua / quán không nhập thêm. Dùng để tạo ra
--                          hàng bán chậm, hàng sắp hết, hàng hết, cho trang Thống kê có cái mà nhắc
CREATE TEMP TABLE mau_hang (
    stt INT PRIMARY KEY, id UUID DEFAULT gen_random_uuid(), goc INT, gia_tri TEXT, ten TEXT, nhom INT, npp INT, dvt TEXT,
    gia_ban BIGINT, gia_nhap BIGINT, ton NUMERIC(12,2), nguong NUMERIC(12,2), hay_ban NUMERIC,
    sl_min NUMERIC, sl_max NUMERIC, buoc NUMERIC, lo_nhap NUMERIC, ngung_ban INT, ngung_nhap INT
) ON COMMIT DROP;
INSERT INTO mau_hang (stt, goc, gia_tri, ten, nhom, npp, dvt, gia_ban, gia_nhap, ton, nguong, hay_ban, sl_min, sl_max, buoc, lo_nhap, ngung_ban, ngung_nhap) VALUES
    ( 1, NULL, NULL, 'Ống nhựa PPR D20 (4m)',            1, 1, 'cây',    45000,    33000,  120,  20,  9.0,   2,  8,   1,  60,  0,  0),
    ( 2, NULL, NULL, 'Ống nhựa PPR D25 (4m)',            1, 1, 'cây',    62000,    49000,   80,  20,  7.0,   2,  6,   1,  40,  0,  0),
    ( 3, NULL, NULL, 'Ống PVC D90 (4m)',                 1, 1, 'cây',   155000,   122000,   40,  10,  3.5,   1,  4,   1,  20,  0,  0),
    ( 4, NULL, NULL, 'Co PPR D20',                       1, 1, 'cái',     3000,     2000,  500, 100,  9.0,   4, 20,   1, 300,  0,  0),
    ( 5, NULL, NULL, 'Tê PPR D25',                       1, 1, 'cái',     5000,     4000,  300,  80,  7.0,   3, 14,   1, 200,  0,  0),
    ( 6, NULL, NULL, 'Van khoá PPR D20',                 1, 1, 'cái',    48000,    36000,   60,  15,  6.0,   1,  4,   1,  30,  0,  0),
    ( 7, NULL, NULL, 'Dây điện đôi 2x1.5 (cuộn 100m)',   1, 1, 'cuộn',   650000,   519000,   15,   5, 0.84,   1,  2,   1,   6,  0,  0),
    ( 8, NULL, NULL, 'Dây điện đơn 2.5 (cuộn 100m)',     1, 1, 'cuộn',   820000,   650000,   10,   4, 0.56,   1,  2,   1,   5,  0,  0),
    ( 9, NULL, NULL, 'Dây điện đôi 2x1.5 bán lẻ',        1, 1, 'mét',     7500,     5400,  300,  60,  6.0,   3, 25, 0.5, 200,  0,  0),
    (10, NULL, NULL, 'Ổ cắm đôi âm tường',               1, 1, 'cái',    65000,    53000,   70,  15,  7.0,   1,  4,   1,  30,  0,  0),
    (11, NULL, NULL, 'Công tắc đơn',                     1, 1, 'cái',    35000,    28000,   90,  20,  7.0,   1,  5,   1,  40,  0,  0),
    (12, NULL, NULL, 'Aptomat 1 pha 32A',                1, 1, 'cái',   125000,   102000,   25,   8,  4.0,   1,  3,   1,  15,  0,  0),
    (13, NULL, NULL, 'Băng keo điện',                    1, 1, 'cuộn',     8000,     7000,  200,  50,  8.0,   1,  6,   1, 100,  0,  0),
    (14, NULL, NULL, 'Máng luồn dây 24x14 (2m)',         1, 1, 'cây',    14000,     9500,   80,  20,  4.0,   2,  8,   1,  50,  0,  0),
    (15, NULL, NULL, 'Keo dán ống PVC',                  1, 1, 'tuýp',    18000,    13000,   40,  10,  5.0,   1,  2,   1,  30,  0,  0),
    (16, NULL, NULL, 'Phích cắm 3 chấu',                 1, 1, 'cái',    22000,    15000,   50,  12,  4.0,   1,  3,   1,  30,  0, 25),
    (17, NULL, NULL, 'Bóng LED bulb 9W',                 1, 1, 'cái',    38000,    27000,  100,  25,  8.0,   1,  4,   1,  60,  0,  0),
    (18, NULL, NULL, 'Đèn LED ốp trần 18W',              1, 1, 'cái',   145000,   112000,   30,   8,  4.0,   1,  3,   1,  15,  0,  0),
    (19, NULL, NULL, 'Máy lọc nước RO 9 lõi',            2, 5, 'bộ',  5900000,  4824000,    6,   2, 0.19,   1,  1,   1,   3,  0,  0),
    (20, NULL, NULL, 'Máy lọc nước RO 10 lõi tủ đứng',   2, 5, 'bộ',  7500000,  5972000,    3,   1, 0.08,   1,  1,   1,   2,  0,  0),
    (21, NULL, NULL, 'Lõi lọc số 1 PP 5 micron',         2, 5, 'cái',    45000,    34000,   80,  20,  5.0,   1,  3,   1,  40,  0,  0),
    (22, NULL, NULL, 'Lõi lọc số 2 than hoạt tính',      2, 5, 'cái',    65000,    52000,   60,  20,  4.0,   1,  2,   1,  30,  0,  0),
    (23, NULL, NULL, 'Lõi lọc số 3 CTO',                 2, 5, 'cái',    65000,    50000,   50,  15,  3.5,   1,  2,   1,  30,  0,  0),
    (24, NULL, NULL, 'Màng RO 100GPD',                   2, 5, 'cái',   650000,   477000,   12,   4, 0.64,   1,  1,   1,   6,  0,  0),
    (25, NULL, NULL, 'Bơm tăng áp máy lọc nước',         2, 5, 'cái',   480000,   355000,    6,   2, 0.32,   1,  1,   1,   3,  0,  0),
    (26, NULL, NULL, 'Bếp từ đôi âm kính',               3, 4, 'cái',  6500000,  5370000,    5,   1, 0.13,   1,  1,   1,   2,  0,  0),
    (27, NULL, NULL, 'Bếp từ đơn',                       3, 4, 'cái',  1250000,   973000,    8,   3, 0.48,   1,  1,   1,   4,  0,  0),
    (28, NULL, NULL, 'Bếp điện từ hồng ngoại đôi',       3, 4, 'cái',  7200000,  5947000,    2,   1, 0.06,   1,  1,   1,   1, 48, 90),
    (29, NULL, NULL, 'Nồi lẩu inox dùng bếp từ',         3, 4, 'cái',   320000,   259000,   15,   5,  0.9,   1,  1,   1,   8,  0,  0),
    (30, NULL, NULL, 'Bộ nồi inox 3 chiếc',              3, 4, 'bộ',   890000,   690000,    8,   3, 0.45,   1,  1,   1,   4,  0,  0),
    (31, NULL, NULL, 'Điều hoà 9000BTU inverter',        4, 4, 'bộ',  8900000,  7194000,    4,   1,  0.1,   1,  1,   1,   2,  0,  0),
    (32, NULL, NULL, 'Điều hoà 12000BTU inverter',       4, 4, 'bộ', 11500000,  8594000,    3,   1, 0.06,   1,  1,   1,   1,  0,  0),
    (33, NULL, NULL, 'Bình nóng lạnh 20L',               4, 4, 'cái',  2650000,  1995000,    7,   3,  0.3,   1,  1,   1,   4,  0,  0),
    (34, NULL, NULL, 'Bình nóng lạnh 30L',               4, 4, 'cái',  3100000,  2627000,    2,   2,  0.8,   1,  1,   1,   1,  0, 60),
    (35, NULL, NULL, 'Quạt trần 5 cánh',                 4, 4, 'cái',  1450000,  1219000,    6,   2, 0.24,   1,  1,   1,   3,  0,  0),
    (36, NULL, NULL, 'Nồi cơm điện 1.8L',                5, 4, 'cái',   890000,   734000,   12,   4, 0.84,   1,  1,   1,   6,  0,  0),
    (37, NULL, NULL, 'Ấm siêu tốc 1.7L',                 5, 4, 'cái',   320000,   272000,   20,   5, 1.75,   1,  2,   1,  10,  0,  0),
    (38, NULL, NULL, 'Quạt đứng',                        5, 4, 'cái',   650000,   511000,   10,   4, 0.84,   1,  2,   1,   6,  0,  0),
    (39, NULL, NULL, 'Quạt treo tường',                  5, 4, 'cái',   480000,   372000,    8,   3,  0.7,   1,  2,   1,   6,  0,  0),
    (40, NULL, NULL, 'Bàn là hơi nước',                  5, 4, 'cái',   450000,   328000,    9,   3, 0.63,   1,  1,   1,   5,  0,  0),
    (41, NULL, NULL, 'Máy xay sinh tố',                  5, 4, 'cái',   750000,   573000,    4,   3,  1.1,   1,  1,   1,   2,  0, 60),
    (42, NULL, NULL, 'Máy sấy tóc',                      5, 4, 'cái',   260000,   189000,    8,   2,  0.4,   1,  1,   1,   4, 41, 90),
    (43, NULL, NULL, 'Đèn LED tuýp 1m2',                 5, 1, 'bộ',    95000,    75000,   60,  15,  5.0,   1,  4,   1,  30,  0,  0),
    (44, NULL, NULL, 'Ổ cắm kéo dài 5m',                 5, 1, 'cái',   135000,    98000,   25,   8,  4.0,   1,  2,   1,  15,  0,  0),
    (45, NULL, NULL, 'Quạt sạc tích điện',               5, 4, 'cái',   890000,   690000,    2,   2, 0.21,   1,  1,   1,   2,  0, 30),
    (46, NULL, NULL, 'Bồn cầu 1 khối',                   6, 2, 'bộ',  3800000,  2880000,    6,   2, 0.16,   1,  1,   1,   2,  0,  0),
    (47, NULL, NULL, 'Bồn cầu 2 khối',                   6, 2, 'bộ',  2200000,  1715000,    8,   3, 0.29,   1,  1,   1,   3,  0,  0),
    (48, NULL, NULL, 'Bồn tiểu nam',                     6, 2, 'cái',  1200000,   921000,    4,   2, 0.11,   1,  1,   1,   2, 66, 90),
    (49, NULL, NULL, 'Chậu rửa mặt treo tường',          6, 2, 'cái',   650000,   542000,   12,   4,  0.7,   1,  2,   1,   5,  0,  0),
    (50, NULL, NULL, 'Vòi chậu nóng lạnh',               6, 2, 'cái',   850000,   690000,   15,   5, 0.84,   1,  2,   1,   6,  0,  0),
    (51, NULL, NULL, 'Sen tắm nóng lạnh',                6, 2, 'bộ',  1650000,  1312000,    9,   3, 0.39,   1,  1,   1,   4,  0,  0),
    (52, NULL, NULL, 'Vòi rửa bát nóng lạnh',            6, 2, 'cái',   780000,   598000,   10,   3,  0.7,   1,  1,   1,   5,  0,  0),
    (53, NULL, NULL, 'Chậu rửa bát inox 2 hố',           6, 2, 'cái',  1850000,  1420000,    5,   2, 0.28,   1,  1,   1,   3,  0,  0),
    (54, NULL, NULL, 'Gương phòng tắm 50x70',            6, 2, 'cái',   350000,   253000,   14,   4,  1.5,   1,  2,   1,   8,  0,  0),
    (55, NULL, NULL, 'Kệ kính phòng tắm',                6, 2, 'cái',   210000,   152000,   10,   3,  1.2,   1,  1,   1,   6,  0,  0),
    (56, NULL, NULL, 'Vòi xịt vệ sinh',                  6, 2, 'bộ',   180000,   146000,   30,  10,  4.0,   1,  2,   1,  15,  0,  0),
    (57, NULL, NULL, 'Phễu thoát sàn inox 12x12',        6, 2, 'cái',    95000,    68000,   40,  10,  4.0,   1,  4,   1,  20,  0,  0),
    -- Ba biến thể của một sản phẩm gốc. Gốc chỉ để gom lại cho dễ nhìn, không có tồn và không bán
    (58, NULL, NULL,    'Dây cấp nước inox',             6, 2, 'cái',    35000,    22000,    0,   0,    0,   0,  0,   1,   0,  0,  0),
    (59, 58,   '40 cm', 'Dây cấp nước inox - 40 cm',     6, 2, 'cái',    35000,    22000,   40,  10,  4.0,   1,  4,   1,  20,  0,  0),
    (60, 58,   '60 cm', 'Dây cấp nước inox - 60 cm',     6, 2, 'cái',    42000,    27000,   40,  10,  4.0,   1,  4,   1,  20,  0,  0),
    (61, 58,   '80 cm', 'Dây cấp nước inox - 80 cm',     6, 2, 'cái',    52000,    34000,   25,   8,  2.0,   1,  3,   1,  15,  0,  0),
    (62, NULL, NULL,    'Gạch lát nền 60x60 bóng kính',  7, 3, 'thùng',   320000,   248000,    0,   0,    0,   0,  0,   1,   0,  0,  0),
    (63, 62,   'Trắng', 'Gạch lát nền 60x60 bóng kính - Trắng', 7, 3, 'thùng',   320000,   248000,   90,  20, 0.68,   2, 10,   1,  30,  0,  0),
    (64, 62,   'Kem',   'Gạch lát nền 60x60 bóng kính - Kem',   7, 3, 'thùng',   320000,   248000,   60,  20, 0.52,   2,  9,   1,  30,  0,  0),
    (65, 62,   'Xám',   'Gạch lát nền 60x60 bóng kính - Xám',   7, 3, 'thùng',   335000,   259000,   40,  15,  0.3,   2,  8,   1,  20,  0,  0),
    (66, NULL, NULL, 'Gạch lát nền 80x80 vân đá',        7, 3, 'thùng',   560000,   432000,   60,  15, 0.45,   2,  7,   1,  25,  0,  0),
    (67, NULL, NULL, 'Gạch ốp tường 30x60',              7, 3, 'thùng',   245000,   195000,  110,  30, 0.83,   2, 10,   1,  40,  0,  0),
    (68, NULL, NULL, 'Gạch chống trơn 30x30',            7, 3, 'thùng',   180000,   141000,   70,  20, 0.98,   2,  6,   1,  30,  0,  0),
    (69, NULL, NULL, 'Gạch thẻ ốp trang trí',            7, 3, 'm²',   280000,   206000, 45.5,  10, 0.83, 1.5,  7, 0.5,  20,  0,  0),
    (70, NULL, NULL, 'Gạch bông trang trí 20x20',        7, 3, 'm²',   420000,   315000,   22,   6,  0.3, 1.5,  5, 0.5,  10, 37, 60),
    (71, NULL, NULL, 'Keo dán gạch 25kg',                7, 3, 'bao',   150000,   118000,   40,  10,  3.5,   1,  5,   1,  30,  0,  0),
    (72, NULL, NULL, 'Keo chà ron 1kg',                  7, 3, 'gói',    25000,    20000,  100,  30,  4.0,   1,  6,   1,  50,  0,  0),
    (73, NULL, NULL, 'Nẹp inox góc gạch (2,5m)',         7, 3, 'cây',    48000,    34000,   50,  15,  2.5,   2,  8,   1,  30,  0,  0),
    (74, NULL, NULL, 'Ke cân bằng gạch (túi 100 cái)',   7, 3, 'túi',    35000,    24000,   40,  10,  2.5,   1,  4,   1,  20,  0,  0);

-- Giỏ hàng của đơn đang lập. Lưu xong một đơn thì dọn, dùng lại cho đơn sau
CREATE TEMP TABLE gio_hang (thu_tu INT, stt INT, so_luong NUMERIC(12,2), don_gia BIGINT, thanh_tien BIGINT) ON COMMIT DROP;

-- Hai hàm nhỏ viết số giống cách app viết: 1560000 -> "1.560.000 đ", 2.50 -> "2,5".
-- pg_temp: hàm tạm, đóng kết nối là mất, không để lại gì trong database
CREATE FUNCTION pg_temp.tien(so BIGINT) RETURNS TEXT LANGUAGE sql AS
    $$ SELECT REPLACE(TO_CHAR(so, 'FM999,999,999,990'), ',', '.') || ' đ' $$;
CREATE FUNCTION pg_temp.viet_so(so NUMERIC) RETURNS TEXT LANGUAGE sql AS
    $$ SELECT REPLACE(TRIM_SCALE(so)::TEXT, '.', ',') $$;

-- -----------------------------------------------------------------------------------------------------
-- BƯỚC 3. Mở cửa hàng và bán suốt 180 ngày
-- -----------------------------------------------------------------------------------------------------
-- Tên biến có chữ v_ ở đầu để không lẫn với tên cột trong bảng.
DO $$
DECLARE
    v_so_ngay   CONSTANT INT := 180;                    -- muốn dài hơn hoặc ngắn hơn thì đổi số này
    v_bay_gio   TIMESTAMPTZ := now();
    v_ngay_cuoi DATE := v_bay_gio::DATE;                -- hôm nay
    v_ngay_dau  DATE := v_ngay_cuoi - v_so_ngay;
    v_ngay      DATE;
    v_shop      UUID := gen_random_uuid();
    v_so_don    INT := 0;                               -- số đơn đã lập, để đánh mã DH000001, DH000002...
    v_so_phieu  INT := 0;                               -- số phiếu nhập đã lập, để đánh mã PN000001...
    v_i INT; v_so_mon INT; v_nhom INT;
    v_gio TIMESTAMPTZ; v_ke_tiep TIMESTAMPTZ; v_luc_huy TIMESTAMPTZ; v_ngay_tra TIMESTAMPTZ; v_luc_nhap TIMESTAMPTZ;
    v_nguoi UUID; v_ten_nguoi TEXT; v_ten_goi UUID;
    v_khach TEXT; v_sdt TEXT; v_la_tho BOOLEAN;
    v_hang RECORD; v_npp RECORD;                        -- RECORD: chứa được nguyên một dòng của câu SELECT
    v_sl NUMERIC(12,2); v_gia BIGINT;
    v_tien_hang BIGINT; v_giam BIGINT; v_tong BIGINT; v_tra_dau BIGINT; v_da_tra BIGINT;
    v_don UUID; v_ma TEXT; v_phieu UUID; v_ly_do TEXT; v_lech NUMERIC(12,2);
BEGIN
    -- setseed: cho máy "bốc thăm" theo một dãy cố định, nên cùng một ngày mà chạy lại thì ra số liệu y như nhau
    PERFORM setseed(0.2026);

    -- 3a. Cửa hàng, tài khoản, nhóm hàng, nhà phân phối
    INSERT INTO shop (id, name, description, address, phone, tax_code, created_at, updated_at)
    VALUES (v_shop, 'Cửa hàng Điện nước Gia dụng (DỮ LIỆU MẪU)',
            'Điện nước, thiết bị vệ sinh, gạch ốp lát, đồ gia dụng', 'Số 1 đường Mẫu, xã Mẫu, tỉnh Mẫu',
            '0900 000 001', '0000000000', v_ngay_dau, v_ngay_dau);
    INSERT INTO account (id, phone, pw_hashed, name, pin_hashed, created_at, updated_at)
    SELECT id, sdt, mk, ten, pin, v_ngay_dau, v_ngay_dau FROM mau_nguoi;
    INSERT INTO shop_account (shop_id, account_id, role_code, created_at, updated_at)
    SELECT v_shop, id, vai_tro, v_ngay_dau, v_ngay_dau FROM mau_nguoi;
    INSERT INTO product_category (id, shop_id, name, created_at, updated_at)
    SELECT id, v_shop, ten, v_ngay_dau, v_ngay_dau FROM mau_nhom;
    INSERT INTO supplier (id, shop_id, name, phone, address, created_at, updated_at)
    SELECT id, v_shop, ten, sdt, dia_chi, v_ngay_dau, v_ngay_dau FROM mau_npp;

    -- 3b. Sản phẩm. LPAD('1', 6, '0') thêm số 0 vào trước cho đủ 6 chữ số: 000001
    -- App xếp món mới tạo lên đầu, nên cho SP000001 "tạo sau cùng" để danh sách hiện theo đúng thứ tự mã
    INSERT INTO product (id, shop_id, product_category_id, parent_id, code, name, sale_price, cost_price, has_stock,
                         min_stock, supplier_id, unit_name, created_at, updated_at)
    SELECT h.id, v_shop, n.id, g.id, 'SP' || LPAD(h.stt::TEXT, 6, '0'), h.ten, h.gia_ban, h.gia_nhap, h.hay_ban > 0,
           h.nguong, p.id, h.dvt, v_ngay_dau - h.stt * INTERVAL '1 minute', v_ngay_dau
    FROM mau_hang h
    JOIN mau_nhom n ON n.stt = h.nhom
    JOIN mau_npp p ON p.stt = h.npp
    LEFT JOIN mau_hang g ON g.stt = h.goc               -- LEFT JOIN: không có sản phẩm gốc thì để trống, vẫn giữ dòng
    ORDER BY h.stt;

    -- Biến thể: mỗi gốc có một thuộc tính (Màu, Chiều dài), mỗi biến thể nối với một giá trị
    FOR v_hang IN SELECT * FROM mau_hang g WHERE EXISTS (SELECT 1 FROM mau_hang c WHERE c.goc = g.stt) LOOP
        INSERT INTO product_attribute (shop_id, product_id, name)
        VALUES (v_shop, v_hang.id, CASE WHEN v_hang.nhom = 7 THEN 'Màu' ELSE 'Chiều dài' END)
        RETURNING id INTO v_ten_goi;                    -- RETURNING ... INTO: lấy lại id vừa sinh ra
        INSERT INTO product_attribute_value (shop_id, attribute_id, value)
        SELECT v_shop, v_ten_goi, gia_tri FROM mau_hang WHERE goc = v_hang.stt ORDER BY stt;
        INSERT INTO product_attribute_link (product_id, attribute_id, value_id)
        SELECT c.id, v_ten_goi, v.id
        FROM mau_hang c
        JOIN product_attribute_value v ON v.attribute_id = v_ten_goi AND v.value = c.gia_tri
        WHERE c.goc = v_hang.stt;
    END LOOP;

    -- 3c. Tồn ban đầu, 7 giờ sáng ngày đầu tiên. type 0 = Tồn ban đầu
    SELECT id INTO v_nguoi FROM mau_nguoi WHERE stt = 2;
    INSERT INTO stock (shop_id, product_id, account_id, amount, balance, type, note, created_at)
    SELECT v_shop, id, v_nguoi, ton, ton, 0, 'Tồn ban đầu', v_ngay_dau + TIME '07:00'
    FROM mau_hang WHERE ton > 0 ORDER BY stt;

    -- 3d. Từng ngày một, từ ngày đầu tới hôm nay
    FOR v_i IN 0..v_so_ngay LOOP
        v_ngay := v_ngay_dau + v_i;

        -- (1) SÁNG SỚM: nhà phân phối nào có món sắp hết thì có thể chở hàng tới
        FOR v_npp IN
            SELECT p.* FROM mau_npp p
            WHERE EXISTS (SELECT 1 FROM mau_hang h
                          WHERE h.npp = p.stt AND h.hay_ban > 0 AND h.ton <= h.nguong AND v_ngay <= v_ngay_cuoi - h.ngung_nhap)
            ORDER BY p.stt
        LOOP
            v_luc_nhap := v_ngay + TIME '07:02' + v_npp.stt * INTERVAL '5 minutes';
            -- random() cho số ngẫu nhiên từ 0 tới dưới 1. Lớn hơn 0,4 thì coi như hôm nay chưa tới, mai xét lại
            CONTINUE WHEN random() > 0.4 OR v_luc_nhap >= v_bay_gio;

            SELECT id, ten INTO v_nguoi, v_ten_nguoi FROM mau_nguoi ORDER BY random() LIMIT 1;
            v_so_phieu := v_so_phieu + 1;
            v_ma := 'PN' || LPAD(v_so_phieu::TEXT, 6, '0');

            -- Thỉnh thoảng giá nhập xê dịch vài phần trăm. LEAST giữ cho giá nhập không vượt 92% giá bán
            UPDATE mau_hang SET gia_nhap = LEAST(ROUND(gia_nhap * (0.98 + random() * 0.05) / 500) * 500, ROUND(gia_ban * 0.92))
            WHERE npp = v_npp.stt AND hay_ban > 0 AND ton <= nguong AND v_ngay <= v_ngay_cuoi - ngung_nhap
              AND gia_nhap >= 10000 AND random() < 0.15;

            INSERT INTO stock_receipt (shop_id, account_id, supplier_id, code, total_amount, client_request_id, created_at)
            SELECT v_shop, v_nguoi, v_npp.id, v_ma, SUM(ROUND(lo_nhap * gia_nhap)), gen_random_uuid(), v_luc_nhap
            FROM mau_hang
            WHERE npp = v_npp.stt AND hay_ban > 0 AND ton <= nguong AND v_ngay <= v_ngay_cuoi - ngung_nhap
            RETURNING id INTO v_phieu;

            -- ROW_NUMBER() OVER (ORDER BY stt): đánh số dòng 1, 2, 3... Trừ 1 vì app đánh số dòng từ 0
            INSERT INTO stock_receipt_product (stock_receipt_id, product_id, product_code, product_name, product_unit_name,
                                               quantity, cost_price, line_total, sort_order)
            SELECT v_phieu, id, 'SP' || LPAD(stt::TEXT, 6, '0'), ten, dvt, lo_nhap, gia_nhap, ROUND(lo_nhap * gia_nhap),
                   ROW_NUMBER() OVER (ORDER BY stt) - 1
            FROM mau_hang
            WHERE npp = v_npp.stt AND hay_ban > 0 AND ton <= nguong AND v_ngay <= v_ngay_cuoi - ngung_nhap;

            -- Cộng tồn, rồi ghi sổ kho. type 3 = Nhập hàng
            UPDATE mau_hang h SET ton = h.ton + r.quantity
            FROM stock_receipt_product r WHERE r.stock_receipt_id = v_phieu AND r.product_id = h.id;
            INSERT INTO stock (shop_id, product_id, account_id, stock_receipt_id, amount, balance, type, note, created_at)
            SELECT v_shop, h.id, v_nguoi, v_phieu, r.quantity, h.ton, 3, 'Nhập hàng ' || v_ma, v_luc_nhap
            FROM stock_receipt_product r JOIN mau_hang h ON h.id = r.product_id
            WHERE r.stock_receipt_id = v_phieu ORDER BY r.sort_order;

            -- Nhật ký thao tác. STRING_AGG nối nhiều dòng thành một đoạn chữ, E'\n' là xuống dòng
            INSERT INTO action_history (shop_id, account_id, account_name, type, action, detail, reference_id, created_at)
            SELECT v_shop, v_nguoi, v_ten_nguoi, 2, 'Nhập hàng',
                   'Mã phiếu: ' || v_ma || E'\nNhà phân phối: ' || v_npp.ten || E'\nTổng tiền: '
                   || pg_temp.tien(SUM(line_total)::BIGINT) || E'\n'
                   || STRING_AGG('- ' || product_name || ': ' || pg_temp.viet_so(quantity) || ' ' || product_unit_name
                                 || ', giá nhập ' || pg_temp.tien(cost_price), E'\n' ORDER BY sort_order),
                   v_phieu, v_luc_nhap
            FROM stock_receipt_product WHERE stock_receipt_id = v_phieu;
        END LOOP;

        -- (2) TRONG NGÀY: cuối tuần đông hơn. Sinh giờ của từng đơn rồi xếp theo thứ tự, sáng đông 8-10 giờ, chiều 15-17 giờ.
        --     LEAD(t) là giờ của đơn kế tiếp, cần biết để việc huỷ đơn luôn nằm trước đơn sau
        FOR v_gio, v_ke_tiep IN
            SELECT t, LEAD(t) OVER (ORDER BY t)
            FROM (SELECT DATE_TRUNC('second', v_ngay::TIMESTAMPTZ + INTERVAL '1 hour' *
                             CASE WHEN random() < 0.55 THEN 7.7 + 3.6 * (random() + random()) / 2
                                  ELSE 13.5 + 4.8 * (random() + random()) / 2 END) AS t
                  FROM generate_series(1, CASE WHEN EXTRACT(ISODOW FROM v_ngay) >= 6 THEN 5 + FLOOR(random() * 5)::INT
                                               ELSE 3 + FLOOR(random() * 3)::INT END)) x
            WHERE t < v_bay_gio - INTERVAL '3 minutes'  -- hôm nay chỉ có đơn tới giờ này thôi
            ORDER BY t
        LOOP
            DELETE FROM gio_hang;
            v_nhom := NULL; v_khach := NULL; v_sdt := NULL; v_la_tho := FALSE; v_ngay_tra := NULL;

            -- Khách nào: 45% là khách quen có ghi tên, còn lại là khách vãng lai.
            -- "ORDER BY -LN(1 - random()) / điểm LIMIT 1" là cách bốc thăm có ưu tiên: điểm càng cao càng dễ trúng
            IF random() < 0.45 THEN
                SELECT ten, sdt, la_tho INTO v_khach, v_sdt, v_la_tho
                FROM mau_khach ORDER BY -LN(1 - random()) / hay_mua LIMIT 1;
            END IF;

            -- Mua mấy món: phần lớn 1 hoặc 2 món. Món đầu bốc tự do, các món sau hay cùng nhóm với món đầu
            v_so_mon := (ARRAY[1, 1, 1, 1, 2, 2, 2, 3, 3, 4, 5])[1 + FLOOR(random() * 11)::INT];
            FOR v_dem IN 1..v_so_mon LOOP
                SELECT h.* INTO v_hang
                FROM mau_hang h
                WHERE h.hay_ban > 0 AND h.ton >= h.buoc AND v_ngay <= v_ngay_cuoi - h.ngung_ban
                  AND NOT EXISTS (SELECT 1 FROM gio_hang g WHERE g.stt = h.stt)
                ORDER BY -LN(1 - random()) / (h.hay_ban * CASE WHEN h.nhom = v_nhom AND h.gia_ban < 1000000 THEN 4 ELSE 1 END)
                LIMIT 1;
                v_nhom := COALESCE(v_nhom, v_hang.nhom);

                -- Số lượng nghiêng về phía ít (random() nhân với chính nó thì nhỏ đi), làm tròn theo bước, không quá số đang có
                v_sl := ROUND((v_hang.sl_min + POWER(random(), 2) * (v_hang.sl_max - v_hang.sl_min))::NUMERIC / v_hang.buoc) * v_hang.buoc;
                v_sl := LEAST(GREATEST(v_sl, v_hang.buoc), FLOOR(v_hang.ton / v_hang.buoc) * v_hang.buoc);

                -- 15% số món được bớt vài phần trăm ngay trên đơn giá, nhưng không bán dưới giá nhập
                v_gia := v_hang.gia_ban;
                IF v_gia >= 20000 AND random() < 0.15 THEN
                    v_gia := GREATEST(ROUND(v_gia * (0.93 + random() * 0.05) / 1000) * 1000, v_hang.gia_nhap);
                END IF;
                INSERT INTO gio_hang VALUES (v_dem - 1, v_hang.stt, v_sl, v_gia, ROUND(v_sl * v_gia));
            END LOOP;

            -- Tình huống "Vẫn bán": hai hôm trước, sổ ghi hết quạt sạc nhưng trên kệ còn một cái, người bán vẫn bán.
            -- Nhờ vậy trang Kho có một món tồn âm để xem app nhắc thế nào
            IF v_ngay = v_ngay_cuoi - 2 AND NOT EXISTS (SELECT 1 FROM mau_hang WHERE stt = 45 AND ton < 0) THEN
                DELETE FROM gio_hang;
                INSERT INTO gio_hang SELECT 0, stt, ton + 1, gia_ban, ROUND((ton + 1) * gia_ban) FROM mau_hang WHERE stt = 45;
            END IF;

            -- Tính tiền: 12% số đơn được bớt thêm khoảng 3% cả đơn, làm tròn xuống nghìn
            SELECT SUM(thanh_tien) INTO v_tien_hang FROM gio_hang;
            v_giam := CASE WHEN v_tien_hang >= 200000 AND random() < 0.12 THEN FLOOR(v_tien_hang * 0.03 / 1000) * 1000 ELSE 0 END;
            v_tong := v_tien_hang - v_giam;

            -- Khách quen, nhất là thợ, có khi đặt cọc hoặc nợ. Phần lớn trả nốt sau vài ngày tới vài tuần
            v_tra_dau := v_tong; v_da_tra := v_tong;
            IF v_khach IS NOT NULL AND v_tong >= 300000 AND random() < (CASE WHEN v_la_tho THEN 0.35 ELSE 0.12 END) THEN
                v_tra_dau := CASE WHEN random() < 0.35 THEN 0 ELSE FLOOR(v_tong * (0.3 + random() * 0.4) / 50000) * 50000 END;
                v_ngay_tra := v_ngay + (3 + FLOOR(random() * 25))::INT + TIME '09:00' + random() * INTERVAL '8 hours';
                IF v_ngay_tra >= v_bay_gio OR random() < 0.18 THEN
                    v_ngay_tra := NULL; v_da_tra := v_tra_dau;      -- vẫn còn nợ
                END IF;
            END IF;

            SELECT id, ten INTO v_nguoi, v_ten_nguoi FROM mau_nguoi ORDER BY -LN(1 - random()) / hay_ban LIMIT 1;
            v_so_don := v_so_don + 1;
            v_ma := 'DH' || LPAD(v_so_don::TEXT, 6, '0');

            -- Lưu đơn. status 1 = Hoàn thành. payment_method 0 = Tiền mặt, 1 = Chuyển khoản (đơn to hay chuyển khoản hơn)
            INSERT INTO sale_order (shop_id, account_id, code, status, goods_total, discount, total_amount, paid_amount,
                                    payment_method, customer_name, customer_phone, note, client_request_id, created_at, updated_at)
            VALUES (v_shop, v_nguoi, v_ma, 1, v_tien_hang, v_giam, v_tong, v_da_tra,
                    CASE WHEN random() < CASE WHEN v_tong >= 1000000 THEN 0.65 ELSE 0.3 END THEN 1 ELSE 0 END,
                    v_khach, v_sdt,
                    CASE WHEN v_tong >= 500000 AND random() < 0.2
                         THEN (ARRAY['Giao trước 5 giờ chiều', 'Giao tận công trình', 'Khách tự chở', 'Gọi trước khi giao'])[1 + FLOOR(random() * 4)::INT] END,
                    gen_random_uuid(), v_gio, COALESCE(v_ngay_tra, v_gio))
            RETURNING id INTO v_don;

            -- Dòng đơn: chép lại tên, giá bán, giá nhập LÚC BÁN, sau này đổi giá thì đơn cũ vẫn đúng
            INSERT INTO sale_order_product (sale_order_id, product_id, product_code, product_name, product_unit_name, product_sale_price,
                                            product_cost_price, product_unit_price, product_quantity, line_total, sort_order)
            SELECT v_don, h.id, 'SP' || LPAD(h.stt::TEXT, 6, '0'), h.ten, h.dvt, h.gia_ban, h.gia_nhap, g.don_gia, g.so_luong, g.thanh_tien, g.thu_tu
            FROM gio_hang g JOIN mau_hang h ON h.stt = g.stt ORDER BY g.thu_tu;

            -- Trừ tồn, ghi sổ kho. type 1 = Bán hàng
            UPDATE mau_hang h SET ton = h.ton - g.so_luong FROM gio_hang g WHERE g.stt = h.stt;
            INSERT INTO stock (shop_id, product_id, account_id, sale_order_id, amount, balance, type, note, created_at)
            SELECT v_shop, h.id, v_nguoi, v_don, -g.so_luong, h.ton, 1, 'Đơn hàng ' || v_ma, v_gio
            FROM gio_hang g JOIN mau_hang h ON h.stt = g.stt ORDER BY g.thu_tu;

            -- Khách trả nốt nợ: chỉ cần thêm dòng nhật ký, số đã trả ở trên đã là số cuối cùng
            IF v_ngay_tra IS NOT NULL THEN
                SELECT id, ten INTO v_nguoi, v_ten_nguoi FROM mau_nguoi ORDER BY random() LIMIT 1;
                INSERT INTO action_history (shop_id, account_id, account_name, type, action, detail, reference_id, created_at)
                VALUES (v_shop, v_nguoi, v_ten_nguoi, 3, 'Thu nợ',
                        'Mã đơn: ' || v_ma || E'\nTổng đơn: ' || pg_temp.tien(v_tong) || E'\nĐã trả: ' || pg_temp.tien(v_tra_dau)
                        || ' → ' || pg_temp.tien(v_tong) || E'\nCòn nợ: 0 đ', v_don, v_ngay_tra);
            END IF;

            -- Khoảng 2,5% số đơn trả đủ bị huỷ ngay sau đó. Chỉ chủ mới huỷ được. type 2 = Huỷ đơn, cộng lại kho
            v_luc_huy := v_gio + LEAST(INTERVAL '25 minutes', (COALESCE(v_ke_tiep, v_gio + INTERVAL '1 hour') - v_gio) / 2);
            IF v_da_tra = v_tong AND v_ngay_tra IS NULL AND v_ngay <> v_ngay_cuoi - 2 AND v_luc_huy < v_bay_gio AND random() < 0.025 THEN
                SELECT id, ten INTO v_nguoi, v_ten_nguoi FROM mau_nguoi WHERE vai_tro = '11' ORDER BY random() LIMIT 1;
                v_ly_do := (ARRAY['Khách đổi ý', 'Khách lấy nhầm loại', 'Khách hẹn hôm khác', 'Gõ nhầm số lượng, lập lại đơn mới'])[1 + FLOOR(random() * 4)::INT];
                UPDATE sale_order SET status = 2, cancelled_at = v_luc_huy, cancel_reason = v_ly_do, updated_at = v_luc_huy WHERE id = v_don;
                UPDATE mau_hang h SET ton = h.ton + g.so_luong FROM gio_hang g WHERE g.stt = h.stt;
                INSERT INTO stock (shop_id, product_id, account_id, sale_order_id, amount, balance, type, note, created_at)
                SELECT v_shop, h.id, v_nguoi, v_don, g.so_luong, h.ton, 2, 'Hủy đơn ' || v_ma, v_luc_huy
                FROM gio_hang g JOIN mau_hang h ON h.stt = g.stt ORDER BY g.thu_tu;
                INSERT INTO action_history (shop_id, account_id, account_name, type, action, detail, reference_id, created_at)
                SELECT v_shop, v_nguoi, v_ten_nguoi, 3, 'Hủy đơn',
                       'Mã đơn: ' || v_ma || E'\nTổng đơn: ' || pg_temp.tien(v_tong) || E'\nKhách đã trả: ' || pg_temp.tien(v_da_tra)
                       || E'\nLý do: ' || v_ly_do || E'\nTrả về kho:\n'
                       || STRING_AGG('- ' || h.ten || ': ' || pg_temp.viet_so(g.so_luong) || ' ' || h.dvt, E'\n' ORDER BY g.thu_tu),
                       v_don, v_luc_huy
                FROM gio_hang g JOIN mau_hang h ON h.stt = g.stt;
            END IF;
        END LOOP;

        -- (3) CUỐI NGÀY mùng 1 và 15: chủ đếm lại hai món, lệch thì ghi vào sổ. type 4 = Kiểm kê
        IF EXTRACT(DAY FROM v_ngay) IN (1, 15) AND v_ngay + TIME '19:00' < v_bay_gio THEN
            SELECT id, ten INTO v_nguoi, v_ten_nguoi FROM mau_nguoi WHERE vai_tro = '11' ORDER BY random() LIMIT 1;
            FOR v_hang IN SELECT * FROM mau_hang WHERE hay_ban > 0 AND buoc = 1 AND ton >= 6 ORDER BY random() LIMIT 2 LOOP
                v_lech := CASE WHEN random() < 0.75 THEN -1 - FLOOR(random() * 2) ELSE 1 END;
                v_ly_do := CASE WHEN v_lech < 0 THEN (ARRAY['Vỡ khi dỡ hàng', 'Lấy làm hàng mẫu', 'Đếm lại cuối kỳ'])[1 + FLOOR(random() * 3)::INT]
                                ELSE 'Đếm lại, lần trước đếm sót' END;
                UPDATE mau_hang SET ton = ton + v_lech WHERE stt = v_hang.stt;
                INSERT INTO stock (shop_id, product_id, account_id, amount, balance, type, note, created_at)
                VALUES (v_shop, v_hang.id, v_nguoi, v_lech, v_hang.ton + v_lech, 4, v_ly_do, v_ngay + TIME '18:50')
                RETURNING id INTO v_phieu;
                INSERT INTO action_history (shop_id, account_id, account_name, type, action, detail, reference_id, created_at)
                VALUES (v_shop, v_nguoi, v_ten_nguoi, 2, 'Kiểm kê',
                        'Sản phẩm: ' || v_hang.ten || ' (SP' || LPAD(v_hang.stt::TEXT, 6, '0') || E')\nTồn: ' || pg_temp.viet_so(v_hang.ton)
                        || ' → ' || pg_temp.viet_so(v_hang.ton + v_lech) || ' ' || v_hang.dvt || E'\nGhi chú: ' || v_ly_do,
                        v_hang.id, v_ngay + TIME '18:50');
            END LOOP;
        END IF;
    END LOOP;

    -- 3e. Giá nhập của sản phẩm là giá của lần nhập gần nhất, giống app
    UPDATE product p SET cost_price = h.gia_nhap FROM mau_hang h WHERE h.id = p.id AND p.cost_price <> h.gia_nhap;

    -- 3f. Tự kiểm trước khi lưu: cộng cả sổ kho phải ra đúng số tồn ở dòng cuối. Sai thì huỷ hết, không để lại số liệu hỏng
    IF EXISTS (SELECT 1 FROM (SELECT SUM(amount) AS tong, (ARRAY_AGG(balance ORDER BY seq DESC))[1] AS cuoi
                              FROM stock WHERE shop_id = v_shop GROUP BY product_id) k WHERE tong <> cuoi) THEN
        RAISE EXCEPTION 'Sổ kho mẫu không khớp, đã huỷ hết. Báo lại lỗi này.';
    END IF;
END $$;

-- -----------------------------------------------------------------------------------------------------
-- BƯỚC 4. In ra đã nạp được gì
-- -----------------------------------------------------------------------------------------------------
SELECT (SELECT COUNT(*) FROM product WHERE shop_id = s.id)                                        AS "Sản phẩm",
       (SELECT COUNT(*) FROM sale_order WHERE shop_id = s.id)                                     AS "Đơn hàng",
       (SELECT COUNT(*) FROM sale_order WHERE shop_id = s.id AND status = 2)                      AS "Đơn huỷ",
       (SELECT COUNT(*) FROM sale_order WHERE shop_id = s.id AND status = 1 AND paid_amount < total_amount) AS "Đơn còn nợ",
       (SELECT COUNT(*) FROM stock_receipt WHERE shop_id = s.id)                                  AS "Phiếu nhập",
       (SELECT COUNT(*) FROM stock WHERE shop_id = s.id)                                          AS "Dòng sổ kho",
       pg_temp.tien((SELECT SUM(total_amount)::BIGINT FROM sale_order WHERE shop_id = s.id AND status = 1)) AS "Doanh thu 6 tháng"
FROM shop s
JOIN shop_account sa ON sa.shop_id = s.id
JOIN account a ON a.id = sa.account_id AND a.phone = '0900000001';

COMMIT;
