"""
SINH BIỂU ĐỒ USE CASE CHO BÁO CÁO (bản nhánh main, 27/12/2026)

Từ MỘT mô hình duy nhất (phần "TRANG ..." bên dưới), script sinh ra 4 loại file để bạn tự chỉnh:
  1. usecase.drawio          – 6 trang, hình UML chuẩn (người que, elip, khung hệ thống, gói) -> mở bằng draw.io, sửa tay
  2. usecase/<trang>.puml     – mã PlantUML (dán vào draw.io: Sắp xếp > Chèn > Nâng cao > PlantUML, hoặc plantuml.com)
  3. usecase/<trang>.mmd      – mã Mermaid (bản phụ – Mermaid không có kiểu use case nên dùng flowchart)
  4. png/usecase_<trang>.png  – ảnh chèn vào báo cáo (vẽ đúng toạ độ như file .drawio; cần thư viện cairocffi)

Cách dùng:   python gen_usecase.py <thư mục đầu ra>
Muốn sửa: đổi tên use case / toạ độ / quan hệ trong phần TRANG rồi chạy lại. Nếu đã sửa tay trong draw.io thì coi
file .drawio là bản chính, ĐỪNG chạy lại script (sẽ ghi đè).

Quy ước:
  - p.uc(khoá, nhãn, x, y[, rộng, cao])  : use case (toạ độ tính trong khung hệ thống)
  - p.actor(khoá, nhãn, x, y)              : tác nhân (toạ độ trên trang)
  - p.assoc(tác_nhân, uc1, uc2...)         : đường liền tác nhân – use case
  - p.inc(gốc, được_gọi)                   : <<include>>  (luôn thực hiện kèm)
  - p.ext(mở_rộng, gốc[, điều_kiện])       : <<extend>>   (chỉ xảy ra khi có điều kiện / người dùng chọn)
  - p.gen(con, cha[, điểm_gấp])            : tổng quát hoá (tam giác rỗng chỉ vào "cha")
Toạ độ trong phần TRANG được class Page tự nhân hệ số VS cho giãn ra.
Quyền của từng việc lấy từ hai hàm getWorkingShop (chủ và nhân viên) / getManagedShop (chỉ chủ) trong
backend/src/main/java/com/thesis/backend/service, và từ các trang trong frontend/components.
"""
import html
import math
import os
import re
import sys
from xml.sax.saxutils import quoteattr

W, H = 180, 60                  # kích thước elip use case mặc định
L, M, R = 20, 310, 600          # x của 3 cột use case (tính trong khung hệ thống)
BW = 800                        # chiều rộng khung hệ thống
BX, BY = 480, 80                # góc trái trên khung hệ thống trên trang
GAP = 108                       # khoảng cách tác nhân -> khung
AW, AH = 34, 64                 # kích thước hình người que
VS = 1.08                       # hệ số giãn chiều dọc (toạ độ y, chiều cao trong phần TRANG được nhân với số này)
F_UC, F_PKG, F_DEP, F_ACT, F_BOUND = 16, 15, 12.5, 16, 19     # cỡ chữ: use case, gói, <<include>>/<<extend>>, tác nhân, tên khung

ST_BOUND = "swimlane;whiteSpace=wrap;html=1;startSize=34;fontStyle=1;fontSize=19;"
ST_PKG = "shape=mxgraph.sysml.package;html=1;overflow=fill;whiteSpace=wrap;labelX={lx};fontSize=15;"
ST_UC = "ellipse;whiteSpace=wrap;html=1;fontSize=16;fillColor=#ffffff;"
ST_ACT = "shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;html=1;outlineConnect=0;fontStyle=1;fontSize=16;labelBackgroundColor=#ffffff;"
ST_ASSOC = "endArrow=none;html=1;rounded=0;"
ST_DEP = ("html=1;verticalAlign=bottom;labelBackgroundColor=#ffffff;endArrow=open;endFill=0;endSize=10;dashed=1;"
          "rounded=0;fontSize=12;")
ST_GEN = "endArrow=block;endFill=0;endSize=16;html=1;rounded=0;"


class Page:
    def __init__(self, slug, name, bh):
        bh = round(bh * VS)
        self.slug, self.name, self.bw, self.bh = slug, name, BW, bh
        self.cells, self.ids, self.n = [], {}, 0
        self.pkgs, self.ucs, self.actors, self.edges = [], {}, {}, []
        self.bound = self._id()
        self._v(self.bound, name, ST_BOUND, "1", BX, BY, BW, bh)

    # ---------- phần sinh XML draw.io ----------
    def _id(self):
        self.n += 1
        return f"c{self.n}"

    def _v(self, i, value, style, parent, x, y, w, h):
        self.cells.append(f'<mxCell id="{i}" value={quoteattr(value)} style="{style}" vertex="1" parent="{parent}">'
                          f'<mxGeometry x="{x}" y="{y}" width="{w}" height="{h}" as="geometry"/></mxCell>')

    def pkg(self, title, x, y, w, h):
        y, h = round(y * VS), round(h * VS)
        v = f'<p style="margin:0px;margin-top:4px;margin-left:10px;text-align:left;"><b>{html.escape(title)}</b></p>'
        lx = min(w - 20, int(len(title) * 8.8) + 40)
        self._v(self._id(), v, ST_PKG.format(lx=lx), self.bound, x, y, w, h)
        self.pkgs.append((title, BX + x, BY + y, w, h, lx))

    def uc(self, key, label, x, y, w=W, h=H):
        if x in (L, M, R):
            x = x + (W - w) // 2          # ô rộng hơn mặc định thì vẫn nằm giữa cột
        y, h = round(y * VS), round(h * VS)
        i = self._id()
        self.ids[key] = i
        self._v(i, label, ST_UC, self.bound, x, y, w, h)
        self.ucs[key] = (label, BX + x, BY + y, w, h)

    def actor(self, key, label, x, y):
        """x, y: toạ độ trên trang (tuyệt đối)."""
        y = round(BY + (y - BY) * VS)
        i = self._id()
        self.ids[key] = i
        self._v(i, label, ST_ACT, "1", x, y, AW, AH)
        self.actors[key] = (label, x, y)

    def left(self, dy=0):
        return BX - GAP + dy

    def right(self, dx=0):
        return BX + BW + GAP - AW + dx

    def _e(self, kind, s, t, style, value="", parent="1", points=None, exitp=None, entryp=None):
        if exitp:
            style += f"exitX={exitp[0]};exitY={exitp[1]};exitDx=0;exitDy=0;"
        if entryp:
            style += f"entryX={entryp[0]};entryY={entryp[1]};entryDx=0;entryDy=0;"
        pts = ""
        if points:
            pts = '<Array as="points">' + "".join(f'<mxPoint x="{a}" y="{b}"/>' for a, b in points) + '</Array>'
        self.cells.append(f'<mxCell id="{self._id()}" value={quoteattr(value)} style="{style}" edge="1" '
                          f'parent="{parent}" source="{self.ids[s]}" target="{self.ids[t]}">'
                          f'<mxGeometry relative="1" as="geometry">{pts}</mxGeometry></mxCell>')
        self.edges.append((kind, s, t, value, points, exitp, entryp))

    def assoc(self, actor, *ucs):
        side = 0 if self.actors[actor][1] < BX else 1      # tác nhân bên trái -> vào mép trái của elip
        for u in ucs:
            self._e("assoc", actor, u, ST_ASSOC, entryp=(side, 0.5))

    def inc(self, base, target):
        self._e("inc", base, target, ST_DEP, "&lt;&lt;include&gt;&gt;", self.bound)

    def ext(self, extension, base, cond=None):
        label = "&lt;&lt;extend&gt;&gt;" + (f"<br>[{html.escape(cond)}]" if cond else "")
        self._e("ext", extension, base, ST_DEP, label, self.bound)

    def gen(self, child, parent, points=None, exitp=None, entryp=None):
        """Tổng quát hoá: child kế thừa parent (mũi tên tam giác rỗng chỉ vào parent).
        exitp / entryp: điểm ra trên child / điểm vào trên parent, toạ độ tương đối (0..1) của hình người que –
        cho mũi tên vào cạnh bên, khỏi đè lên tên tác nhân viết dưới chân."""
        style = ST_GEN + ("edgeStyle=orthogonalEdgeStyle;" if points else "")
        self._e("gen", child, parent, style, "", "1", points, exitp, entryp)

    def gen_from_right_below(self, child, parent):
        """child (bên phải khung) -> parent (bên trái khung): đi vòng dưới khung, vào cạnh trái của parent."""
        cx, cy = self.actors[child][1], self.actors[child][2]
        px, py = self.actors[parent][1], self.actors[parent][2]
        y_exit, y_in = cy + AH * 0.85, py + AH * 0.85
        self.gen(child, parent, [(cx + AW + 50, y_exit), (cx + AW + 50, below(self)), (px - 60, below(self)),
                                 (px - 60, y_in)], (1, 0.85), (0, 0.85))

    def page_w(self):
        return BX + BW + GAP + 120

    def page_h(self):
        return BY + self.bh + 160

    def xml(self, pid):
        return (f'<diagram id="{pid}" name={quoteattr(self.name)}><mxGraphModel dx="1600" dy="1000" grid="1" '
                f'gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" '
                f'pageWidth="{self.page_w()}" pageHeight="{self.page_h()}" math="0" shadow="0"><root>'
                f'<mxCell id="0"/><mxCell id="1" parent="0"/>{"".join(self.cells)}</root></mxGraphModel></diagram>')


def below(p):
    return BY + p.bh + 50


pages = []

# ============================================================ 0. TỔNG QUÁT
p = Page("tong_quat", "Hệ thống quản lý bán hàng và tồn kho", 1140)
p.pkg("Tài khoản, đăng nhập và cửa hàng", 12, 46, 776, 308)
p.uc("TK1", "Đăng nhập / Đăng xuất", L, 78)
p.uc("TK2", "Đổi mật khẩu của mình", L, 146)
p.uc("TK3", "Đổi PIN của mình", L, 214)
p.uc("TK4", "Đổi người nhanh bằng PIN", L, 282)
p.uc("TK5", "Quản lý tài khoản", R, 78)
p.uc("TK7", "Quản lý cửa hàng, gán người làm", R, 146)
p.uc("TK6", "Xem nhật ký lỗi, nhật ký tài khoản", R, 214)
p.pkg("Sản phẩm và danh mục", 12, 366, 776, 170)
p.uc("SP1", "Xem, tìm kiếm sản phẩm (kèm ảnh)", L, 430)
p.uc("SP2", "Quản lý sản phẩm, danh mục, NPP", R, 396)
p.uc("SP3", "Nhập sản phẩm từ Excel, từ ảnh", R, 464)
p.pkg("Kho hàng", 12, 548, 776, 168)
p.uc("K1", "Lập phiếu nhập", L, 578)
p.uc("K2", "Xem tồn, sổ kho, hàng sắp hết", L, 646)
p.uc("K4", "Kiểm kê", R, 612)
p.pkg("Bán hàng", 12, 728, 776, 166)
p.uc("B1", "Lập và lưu đơn", L, 756)
p.uc("B2", "Tra cứu đơn, thu nợ", L, 824)
p.uc("B3", "In hóa đơn", M, 790)
p.uc("B4", "Hủy đơn đã hoàn thành", R, 790)
p.pkg("Thống kê và cài đặt cửa hàng", 12, 906, 776, 222)
p.uc("R3", "Xuất sổ doanh thu Excel (S1a-HKD)", M, 924)
p.uc("R1", "Xem thống kê", R, 924)
p.uc("R4", "Xem nhật ký thao tác", R, 992)
p.uc("R5", "Sửa thông tin cửa hàng", R, 1060)
p.actor("ND", "Người dùng", p.left(), BY + 90)
p.actor("NV", "Nhân viên", p.left(), BY + 520)
p.actor("AD", "Quản trị viên", p.right(), BY + 130)
p.actor("CHU", "Chủ cửa hàng", p.right(), BY + 690)
p.assoc("ND", "TK1", "TK2")
p.assoc("NV", "TK3", "TK4", "SP1", "K1", "K2", "B1", "B2")
p.assoc("AD", "TK5", "TK6", "TK7")
p.assoc("CHU", "SP2", "SP3", "K4", "B4", "R1", "R4", "R5")
p.ext("B3", "B1")
p.ext("B3", "B2")
p.ext("R3", "R1")
_nd, _nv, _ad = p.actors["ND"], p.actors["NV"], p.actors["AD"]
p.gen("NV", "ND", [(_nv[1] - 30, _nv[2] + AH / 2), (_nd[1] - 30, _nd[2] + AH / 2)], (0, 0.5), (0, 0.5))
p.gen("AD", "ND", [(_ad[1] + AW / 2, BY - 30), (_nd[1] + AW / 2, BY - 30)], (0.5, 0), (0.5, 0))
p.gen_from_right_below("CHU", "NV")
pages.append(p)

# ============================================================ 1. TÀI KHOẢN VÀ CỬA HÀNG
p = Page("tai_khoan", "Phân hệ Tài khoản, đăng nhập và cửa hàng", 990)
p.pkg("Đăng nhập và đổi người", 12, 46, 776, 372)
p.uc("DN", "Đăng nhập bằng số điện thoại", L, 78)
p.uc("DX", "Đăng xuất", L, 146)
p.uc("DMK", "Đổi mật khẩu của mình", L, 214)
p.uc("DPIN", "Đổi PIN của mình", L, 282)
p.uc("DOI", "Đổi người nhanh bằng PIN", L, 350)
p.uc("XT", "Xác thực số điện thoại và mật khẩu", R, 78)
p.uc("CHON", "Chọn cửa hàng", M, 146)
p.uc("KHOADN", "Khóa tạm khi sai 5 lần", R, 170)
p.uc("KTPIN", "Kiểm tra PIN", R, 350)
p.uc("KHOAPIN", "Khóa PIN khi sai 5 lần", R, 260)
p.pkg("Quản trị hệ thống", 12, 430, 776, 548)
p.uc("TAO", "Tạo tài khoản, đặt PIN", M, 462)
p.uc("SUA", "Sửa tên, số điện thoại", M, 530)
p.uc("KHOA", "Khóa / mở khóa tài khoản", M, 598)
p.uc("RS", "Đặt lại mật khẩu / PIN", M, 666)
p.uc("QL", "Quản lý tài khoản (xem danh sách)", R, 560)
p.uc("TCH", "Tạo, sửa cửa hàng", M, 746)
p.uc("GAN", "Gán người làm, chọn vai trò", M, 814)
p.uc("QLCH", "Quản lý cửa hàng (xem danh sách)", R, 780)
p.uc("DXL", "Đánh dấu lỗi đã xử lý / mở lại", M, 908)
p.uc("NKT", "Xem nhật ký tài khoản", R, 684)
p.uc("NKL", "Xem nhật ký lỗi hệ thống", R, 908)
p.actor("ND", "Người dùng", p.left(), BY + 100)
p.actor("NV", "Nhân viên", p.left(), BY + 330)
p.actor("AD", "Quản trị viên", p.right(), BY + 700)
p.assoc("ND", "DN", "DX", "DMK")
p.assoc("NV", "DPIN", "DOI")
p.assoc("AD", "QL", "QLCH", "NKL", "NKT")
_nd, _nv, _ad = p.actors["ND"], p.actors["NV"], p.actors["AD"]
p.gen("NV", "ND", [(_nv[1] - 30, _nv[2] + AH / 2), (_nd[1] - 30, _nd[2] + AH / 2)], (0, 0.5), (0, 0.5))
p.gen("AD", "ND", [(_ad[1] + AW / 2, BY - 30), (_nd[1] + AW / 2, BY - 30)], (0.5, 0), (0.5, 0))
p.inc("DN", "XT")
p.ext("KHOADN", "XT")
p.ext("CHON", "DN")
p.inc("DOI", "KTPIN")
p.ext("KHOAPIN", "KTPIN")
for k in ("TAO", "SUA", "KHOA", "RS"):
    p.ext(k, "QL")
for k in ("TCH", "GAN"):
    p.ext(k, "QLCH")
p.ext("DXL", "NKL")
pages.append(p)

# ============================================================ 2. SẢN PHẨM
p = Page("san_pham", "Phân hệ Sản phẩm và danh mục", 850)
p.pkg("Tra cứu sản phẩm", 15, 50, 770, 210)
p.uc("XDS", "Xem danh sách sản phẩm và tồn kho", L, 125)
p.uc("TK", "Tìm kiếm theo tên, mã", M, 60)
p.uc("LOC", "Lọc theo danh mục", M, 125)
p.uc("ANH", "Xem ảnh sản phẩm", M, 190)
p.uc("GIANHAP", "Xem giá nhập (che sẵn)", R, 125)
p.pkg("Quản lý sản phẩm, danh mục (chỉ Chủ cửa hàng)", 15, 275, 770, 560)
p.uc("BT", "Tạo biến thể theo thuộc tính", L, 304)
p.uc("ANHSP", "Tải ảnh sản phẩm lên", L, 390)
p.uc("THEM", "Thêm sản phẩm", R, 304)
p.uc("KTTT", "Kiểm tra thông tin sản phẩm", M, 390)
p.uc("CN", "Cập nhật sản phẩm, đổi giá", R, 372)
p.uc("NGUNG", "Ngừng kinh doanh / mở lại sản phẩm", R, 440)
p.uc("DM", "Quản lý danh mục", R, 508)
p.uc("NPP", "Quản lý nhà phân phối", R, 576)
p.uc("XEMLAI", "Xem lại và sửa từng dòng", L, 710)
p.uc("EXCEL", "Nhập sản phẩm từ tệp Excel", M, 660)
p.uc("AI", "Đọc sản phẩm từ ảnh bằng AI", M, 760)
p.uc("NHAPHL", "Nhập nhiều sản phẩm cùng lúc", R, 710)
p.actor("NV", "Nhân viên", p.left(), BY + 105)
p.actor("CHU", "Chủ cửa hàng", p.right(), BY + 480)
p.assoc("NV", "XDS")
p.assoc("CHU", "GIANHAP", "THEM", "CN", "NGUNG", "DM", "NPP", "NHAPHL")
p.ext("TK", "XDS")
p.ext("LOC", "XDS")
p.ext("ANH", "XDS")
p.inc("THEM", "KTTT")
p.inc("CN", "KTTT")
p.ext("BT", "THEM")
p.ext("ANHSP", "THEM")
p.gen("EXCEL", "NHAPHL")
p.gen("AI", "NHAPHL")
p.inc("EXCEL", "XEMLAI")
p.inc("AI", "XEMLAI")
p.gen_from_right_below("CHU", "NV")
pages.append(p)

# ============================================================ 3. KHO
p = Page("kho", "Phân hệ Kho hàng", 660)
p.pkg("Nhập hàng", 15, 50, 535, 190)
p.uc("PN", "Lập phiếu nhập", L, 90)
p.uc("LSPN", "Xem lại phiếu nhập", L, 165)
p.uc("GIA", "Đổi giá nhập của sản phẩm", M, 90)
p.uc("EXN", "Đọc danh sách hàng từ Excel", M, 165)
p.pkg("Theo dõi tồn kho", 15, 255, 535, 190)
p.uc("XTON", "Xem tồn kho", L, 295)
p.uc("SK", "Xem sổ kho", L, 370)
p.uc("CB", "Lọc hàng sắp hết, hết hàng", M, 295)
p.uc("TON", "Ghi một dòng vào sổ kho", R, 380)
p.pkg("Kiểm kê (chỉ Chủ cửa hàng)", 250, 460, 535, 185)
p.uc("DC", "Tính phần chênh lệch", M, 495)
p.uc("KK", "Kiểm kê", R, 495)
p.uc("NGUONG", "Đặt ngưỡng sắp hết", R, 570)
p.actor("NV", "Nhân viên", p.left(), BY + 200)
p.actor("CHU", "Chủ cửa hàng", p.right(), BY + 500)
p.assoc("NV", "PN", "LSPN", "XTON", "SK")
p.assoc("CHU", "KK", "NGUONG")
p.ext("GIA", "PN")
p.ext("EXN", "PN")
p.inc("PN", "TON")
p.inc("KK", "DC")
p.inc("DC", "TON")
p.ext("CB", "XTON")
p.gen_from_right_below("CHU", "NV")
pages.append(p)

# ============================================================ 4. BÁN HÀNG
p = Page("ban_hang", "Phân hệ Bán hàng", 1165)
p.pkg("Lập giỏ hàng (chỉ nằm trên máy đang dùng)", 15, 50, 770, 330)
p.uc("LAP", "Lập giỏ hàng", L, 195)
p.uc("THEM", "Thêm sản phẩm vào giỏ", M, 85)
p.uc("SUA", "Sửa số lượng / xóa sản phẩm", M, 160)
p.uc("TTK", "Nhập thông tin khách, ghi chú", M, 235)
p.uc("HUYNHAP", "Xóa giỏ", M, 305)
p.uc("XTON", "Xem tồn kho khi thêm", R, 85)
p.uc("TINH", "Tính tổng tiền", R, 160)
p.uc("GIAM", "Giảm giá cả đơn / sửa đơn giá", R, 235)
p.pkg("Thanh toán và lưu đơn (một giao dịch CSDL)", 15, 395, 770, 290)
p.uc("XN", "Thanh toán, lưu đơn", L, 480)
p.uc("THIEU", "Thiếu hàng: sửa đơn hoặc vẫn bán", L, 605)
p.uc("KT", "Kiểm tra tồn kho", R, 430)
p.uc("TT", "Ghi số tiền trả (đủ, đặt cọc, nợ)", R, 516)
p.uc("TRU", "Trừ kho, ghi sổ kho", R, 605)
p.pkg("In hóa đơn (trên trình duyệt)", 15, 700, 770, 165)
p.uc("IN", "In hóa đơn (A4, A5 hoặc giấy cuộn)", M, 748)
p.uc("KHO", "Chọn khổ giấy, cỡ chữ", R, 716)
p.uc("TAM", "Sửa tạm tên, địa chỉ khách", R, 790)
p.pkg("Tra cứu, thu nợ", 15, 880, 770, 270)
p.uc("CT", "Xem chi tiết đơn", L, 915)
p.uc("DS", "Xem danh sách đơn", L, 1000)
p.uc("THUNO", "Thu nợ", M, 915)
p.uc("LOC", "Lọc theo ngày, người bán, còn nợ…", M, 1000)
p.uc("GIAMTRA", "Sửa giảm số đã trả (ghi lý do)", R, 915)
p.uc("HUY", "Hủy đơn đã hoàn thành", R, 1006)
p.uc("HOAN", "Cộng hàng lại vào kho", M, 1082)
p.actor("NV", "Nhân viên", p.left(), BY + 520)
p.actor("CHU", "Chủ cửa hàng", p.right(), BY + 960)
p.assoc("NV", "LAP", "XN", "CT", "DS")
p.assoc("CHU", "GIAMTRA", "HUY")
p.inc("LAP", "THEM")
for k in ("SUA", "TTK", "HUYNHAP"):
    p.ext(k, "LAP")
p.inc("THEM", "XTON")
p.inc("THEM", "TINH")
p.inc("SUA", "TINH")
p.ext("GIAM", "SUA")
p.inc("XN", "KT")
p.inc("XN", "TT")
p.inc("XN", "TRU")
p.ext("THIEU", "XN")
p.ext("IN", "XN")
p.ext("IN", "CT")
p.inc("IN", "KHO")
p.ext("TAM", "IN")
p.ext("THUNO", "CT")
p.ext("LOC", "DS")
p.ext("GIAMTRA", "THUNO")
p.inc("HUY", "HOAN")
p.gen_from_right_below("CHU", "NV")
pages.append(p)

# ============================================================ 5. THỐNG KÊ
p = Page("bao_cao", "Phân hệ Thống kê", 660)
p.pkg("Thống kê và nhật ký (chỉ Chủ cửa hàng)", 15, 50, 770, 595)
p.uc("DT", "Xem doanh thu, lãi gộp, còn nợ", L, 90)
p.uc("SP", "Xem hàng bán chạy, bán ít", L, 170)
p.uc("BCM", "Xem hàng bán chậm, vốn đọng", L, 250)
p.uc("SH", "Xem hàng sắp hết, hết hàng", L, 330)
p.uc("NB", "Xem theo người bán, theo giờ bán", L, 410)
p.uc("NK", "Xem nhật ký thao tác", L, 490)
p.uc("TTCH", "Sửa thông tin cửa hàng", L, 570)
p.uc("KY", "Chọn khoảng thời gian", M + 20, 215)
p.uc("XL", "Xuất sổ doanh thu (S1a-HKD)", R, 90)
p.uc("XL2", "Xuất Excel các bảng thống kê", R, 170)
p.actor("CHU", "Chủ cửa hàng", p.left(), BY + 290)
p.assoc("CHU", "DT", "SP", "BCM", "SH", "NB", "NK", "TTCH")
p.inc("DT", "KY")
p.inc("SP", "KY")
p.inc("NB", "KY")
p.ext("XL", "DT")
p.ext("XL2", "DT")
pages.append(p)


# =====================================================================================================
# PlantUML + Mermaid (bản mã để tự vẽ lại)
# =====================================================================================================
def plain(label):
    """Bỏ thẻ HTML / ký tự đặc biệt draw.io trong nhãn quan hệ."""
    return html.unescape(re.sub(r"<br\s*/?>", " ", label))


def trong_goi(pg, goi):
    """Các use case nằm lọt trong khung của một gói (so theo toạ độ)."""
    (title, px, py, pw, ph, lx) = goi
    return [k for k, (lab, x, y, w, h) in pg.ucs.items()
            if px <= x and x + w <= px + pw + 1 and py <= y and y + h <= py + ph + 1]


def ngoai_goi(pg):
    """Use case đứng riêng, không thuộc gói nào (vd. "Ghi một dòng vào sổ kho" dùng chung cho cả nhập hàng và kiểm kê).
    Phải khai báo riêng, nếu không PlantUML / Mermaid sẽ vẽ một ô chỉ có chữ khoá, vd. "TON"."""
    da_co = {k for goi in pg.pkgs for k in trong_goi(pg, goi)}
    return [k for k in pg.ucs if k not in da_co]


def to_puml(pg):
    out = ["@startuml", "' " + pg.name + " – sinh từ gen_usecase.py (bố cục PlantUML tự sắp, có thể khác file .drawio)",
           "left to right direction", "skinparam defaultFontName \"DejaVu Sans\"", "skinparam shadowing false",
           "skinparam packageStyle rectangle", "skinparam usecase {", "  BackgroundColor white", "  BorderColor black",
           "}", "skinparam actorStyle stick", ""]
    left_actors = [k for k, (lab, x, y) in pg.actors.items() if x < BX]
    for k in left_actors:
        out.append(f'actor "{pg.actors[k][0]}" as {k}')
    out.append(f'rectangle "{pg.name}" {{')
    # gán use case vào gói theo toạ độ
    for goi in pg.pkgs:
        out.append(f'  package "{goi[0]}" {{')
        for k in trong_goi(pg, goi):
            out.append(f'    usecase "{pg.ucs[k][0]}" as {k}')
        out.append("  }")
    for k in ngoai_goi(pg):
        out.append(f'  usecase "{pg.ucs[k][0]}" as {k}')
    out.append("}")
    for k, (lab, x, y) in pg.actors.items():
        if k not in left_actors:
            out.append(f'actor "{lab}" as {k}')
    out.append("")
    for kind, s, t, value, pts, exitp, entryp in pg.edges:
        if kind == "assoc":
            out.append(f"{s} -- {t}" if s in left_actors else f"{t} -- {s}")
        elif kind == "inc":
            out.append(f"{s} ..> {t} : <<include>>")
        elif kind == "ext":
            cond = re.search(r"\[(.*)\]", plain(value))
            out.append(f"{s} ..> {t} : <<extend>>" + (f"\\n[{cond.group(1)}]" if cond else ""))
        elif kind == "gen":
            out.append(f"{s} --|> {t}")
    out.append("@enduml")
    return "\n".join(out) + "\n"


def to_mmd(pg):
    out = [f"%% USE CASE – {pg.name}. Sinh từ gen_usecase.py (27/12/2026) – bản phụ: Mermaid không có kiểu use case,",
           "%% nên tác nhân vẽ bằng hình chữ nhật, use case bằng hình viên thuốc. Bản chính: usecase.drawio.",
           "%% Nét liền không mũi tên = tác nhân thực hiện use case; «include»: gốc -> phần luôn làm kèm;",
           "%% «extend»: phần mở rộng -> use case gốc (chỉ xảy ra khi có điều kiện); «tổng quát hoá»: con -> cha.",
           "flowchart LR"]
    for k, (lab, x, y) in pg.actors.items():
        out.append(f'    {k}["{lab}"]')
    out.append(f'    subgraph HT["{pg.name}"]')
    for i, goi in enumerate(pg.pkgs):
        out.append(f'        subgraph G{i}["{goi[0]}"]')
        for k in trong_goi(pg, goi):
            out.append(f'            {k}(["{pg.ucs[k][0]}"])')
        out.append("        end")
    for k in ngoai_goi(pg):
        out.append(f'        {k}(["{pg.ucs[k][0]}"])')
    out.append("    end")
    for kind, s, t, value, pts, exitp, entryp in pg.edges:
        if kind == "assoc":
            out.append(f"    {s} --- {t}")
        elif kind == "inc":
            out.append(f'    {s} -.->|"«include»"| {t}')
        elif kind == "ext":
            cond = re.search(r"\[(.*)\]", plain(value))
            out.append(f'    {s} -.->|"«extend»' + (f" [{cond.group(1)}]" if cond else "") + f'"| {t}')
        elif kind == "gen":
            out.append(f'    {s} -->|"«tổng quát hoá»"| {t}')
    return "\n".join(out) + "\n"


# =====================================================================================================
# Vẽ PNG đúng toạ độ của file .drawio (cairocffi)
# =====================================================================================================
def render_png(pg, path, scale=2.5):
    import cairocffi as cairo
    font = "DejaVu Sans"

    # khung bao toàn bộ nội dung để cắt ảnh
    xs, ys = [BX, BX + BW], [BY, BY + pg.bh]
    for lab, x, y in pg.actors.values():
        xs += [x - 45, x + AW + 45]
        ys += [y, y + AH + 22]
    for kind, s, t, v, pts, exitp, entryp in pg.edges:
        for a, b in (pts or []):
            xs.append(a)
            ys.append(b)
    x0, y0, x1, y1 = min(xs) - 20, min(ys) - 20, max(xs) + 20, max(ys) + 20
    surf = cairo.ImageSurface(cairo.FORMAT_RGB24, int((x1 - x0) * scale), int((y1 - y0) * scale))
    c = cairo.Context(surf)
    c.scale(scale, scale)
    c.translate(-x0, -y0)
    c.set_source_rgb(1, 1, 1)
    c.paint()
    c.set_line_join(cairo.LINE_JOIN_ROUND)

    def text_w(s, size, bold=False):
        c.select_font_face(font, cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD if bold else cairo.FONT_WEIGHT_NORMAL)
        c.set_font_size(size)
        return c.text_extents(s)[4]

    def wrap(s, size, maxw, bold=False):
        words, lines, cur = s.split(), [], ""
        for wd in words:
            t = (cur + " " + wd).strip()
            if text_w(t, size, bold) <= maxw or not cur:
                cur = t
            else:
                lines.append(cur)
                cur = wd
        if cur:
            lines.append(cur)
        return lines

    def wrap_even(s, size, maxw, bold=False):
        """Ngắt dòng cho các dòng dài gần bằng nhau: thu hẹp dần bề rộng chừng nào số dòng chưa tăng."""
        best = wrap(s, size, maxw, bold)
        w = maxw
        while w > 40:
            w -= 4
            t = wrap(s, size, w, bold)
            if len(t) > len(best) or max(text_w(ln, size, bold) for ln in t) > w:
                break
            best = t
        return best

    def draw_text_center(lines, cx, cy, size, bold=False, lh=1.22):
        c.select_font_face(font, cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD if bold else cairo.FONT_WEIGHT_NORMAL)
        c.set_font_size(size)
        total = len(lines) * size * lh
        y = cy - total / 2 + size * 0.95
        c.set_source_rgb(0, 0, 0)
        for ln in lines:
            w = c.text_extents(ln)[4]
            c.move_to(cx - w / 2, y)
            c.show_text(ln)
            c.new_path()
            y += size * lh

    # --- khung hệ thống
    c.set_source_rgb(0, 0, 0)
    c.set_line_width(1.4)
    c.rectangle(BX, BY, BW, pg.bh)
    c.stroke()
    c.move_to(BX, BY + 34)
    c.line_to(BX + BW, BY + 34)
    c.stroke()
    draw_text_center([pg.name], BX + BW / 2, BY + 17, F_BOUND, bold=True)

    # --- gói (dạng SysML package: nhãn trong ô có góc vát)
    for title, px, py, pw, ph, lx in pg.pkgs:
        c.set_line_width(1.0)
        c.set_source_rgb(0, 0, 0)
        c.new_path()
        c.rectangle(px, py, pw, ph)
        c.stroke()
        tw = text_w(title, F_PKG, True) + 24
        c.move_to(px, py + 24)
        c.line_to(px + tw, py + 24)
        c.line_to(px + tw + 10, py + 12)
        c.line_to(px + tw + 10, py)
        c.stroke()
        c.select_font_face(font, cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD)
        c.set_font_size(F_PKG)
        c.move_to(px + 10, py + 17)
        c.show_text(title)
        c.new_path()

    # --- hình học các đầu mút
    def center(k):
        if k in pg.ucs:
            lab, x, y, w, h = pg.ucs[k]
            return x + w / 2, y + h / 2
        lab, x, y = pg.actors[k]
        return x + AW / 2, y + AH / 2

    def clip(k, fx, fy):
        """Điểm trên biên hình k nằm trên đoạn từ tâm k tới (fx, fy)."""
        cx, cy = center(k)
        dx, dy = fx - cx, fy - cy
        if dx == 0 and dy == 0:
            return cx, cy
        if k in pg.ucs:
            lab, x, y, w, h = pg.ucs[k]
            a, b = w / 2, h / 2
            t = 1 / math.sqrt((dx / a) ** 2 + (dy / b) ** 2)
        else:
            a, b = AW / 2, AH / 2
            t = min(a / abs(dx) if dx else 1e9, b / abs(dy) if dy else 1e9)
        return cx + dx * t, cy + dy * t

    def arrow_open(xa, ya, xb, yb, size=10):
        c.new_path()
        ang = math.atan2(yb - ya, xb - xa)
        for s in (+1, -1):
            c.move_to(xb, yb)
            c.line_to(xb - size * math.cos(ang + s * 0.42), yb - size * math.sin(ang + s * 0.42))
        c.stroke()

    def arrow_triangle(xa, ya, xb, yb, size=16):
        ang = math.atan2(yb - ya, xb - xa)
        p1 = (xb - size * math.cos(ang + 0.45), yb - size * math.sin(ang + 0.45))
        p2 = (xb - size * math.cos(ang - 0.45), yb - size * math.sin(ang - 0.45))
        c.new_path()
        c.move_to(xb, yb)
        c.line_to(*p1)
        c.line_to(*p2)
        c.close_path()
        c.set_source_rgb(1, 1, 1)
        c.fill_preserve()
        c.set_source_rgb(0, 0, 0)
        c.stroke()

    def fixed(k, rel):
        if k in pg.ucs:
            lab, x, y, w, h = pg.ucs[k]
        else:
            lab, x, y = pg.actors[k]
            w, h = AW, AH
        return x + w * rel[0], y + h * rel[1]

    labels = []
    for kind, s, t, value, pts, exitp, entryp in pg.edges:
        sx, sy = center(s)
        tx, ty = center(t)
        route = [(sx, sy)] + list(pts or []) + [(tx, ty)]
        if entryp:
            route[-1] = fixed(t, entryp)
        if exitp:
            route[0] = fixed(s, exitp)
        else:
            route[0] = clip(s, *route[1])
            if kind == "assoc" and route[1][1] - sy > 1.6 * abs(route[1][0] - sx):
                route[0] = (sx + (6 if route[1][0] > sx else -6), sy + AH / 2 + F_ACT * 1.25 + 5)
        if not entryp:
            route[-1] = clip(t, *route[-2])
        c.set_source_rgb(0, 0, 0)
        c.set_line_width(1.1)
        c.set_dash([6, 4] if kind in ("inc", "ext") else [])
        c.new_path()
        c.move_to(*route[0])
        for pt in route[1:]:
            c.line_to(*pt)
        c.stroke()
        c.set_dash([])
        if kind in ("inc", "ext"):
            arrow_open(*route[-2], *route[-1])
            # nhãn ở giữa đoạn
            mx, my = (route[0][0] + route[-1][0]) / 2, (route[0][1] + route[-1][1]) / 2
            flat = abs(route[-1][1] - route[0][1]) < 14        # gần nằm ngang -> chữ nằm trên đường, còn thấy mũi tên
            labels.append((plain(value), mx, my, flat))
        elif kind == "gen":
            arrow_triangle(*route[-2], *route[-1])

    # --- use case
    for k, (lab, x, y, w, h) in pg.ucs.items():
        c.new_path()
        c.save()
        c.translate(x + w / 2, y + h / 2)
        c.scale(w / 2, h / 2)
        c.arc(0, 0, 1, 0, 2 * math.pi)
        c.restore()
        c.set_source_rgb(1, 1, 1)
        c.fill_preserve()
        c.set_source_rgb(0, 0, 0)
        c.set_line_width(1.2)
        c.stroke()
        size = F_UC
        lines = wrap_even(lab, size, w * 0.84)
        while len(lines) * size * 1.22 > h * 0.90 and size > 9.5:
            size -= 0.5
            lines = wrap_even(lab, size, w * 0.86)
        if size < F_UC:
            print(f"  [{pg.slug}] chữ thu nhỏ còn {size}: {lab!r} ({w}x{h}, {len(lines)} dòng)")
        draw_text_center(lines, x + w / 2, y + h / 2, size)

    # --- nhãn quan hệ (nền trắng)
    for text, mx, my, flat in labels:
        parts = text.replace("] ", "]").split(" [")
        lines = [parts[0]] + (["[" + parts[1]] if len(parts) > 1 else [])
        size = F_DEP
        wmax = max(text_w(ln, size) for ln in lines)
        hh = len(lines) * size * 1.2
        if flat:
            my -= hh / 2 + 3
        c.new_path()
        c.set_source_rgb(1, 1, 1)
        c.rectangle(mx - wmax / 2 - 2, my - hh / 2 - 1, wmax + 4, hh + 2)
        c.fill()
        draw_text_center(lines, mx, my, size, lh=1.2)

    # --- tác nhân (người que)
    for k, (lab, x, y) in pg.actors.items():
        c.set_source_rgb(0, 0, 0)
        c.set_line_width(1.4)
        c.new_path()
        c.arc(x + AW / 2, y + 8, 8, 0, 2 * math.pi)
        c.stroke()
        c.move_to(x + AW / 2, y + 16)
        c.line_to(x + AW / 2, y + AH * 2 / 3)
        c.move_to(x, y + AH / 3)
        c.line_to(x + AW, y + AH / 3)
        c.move_to(x + AW / 2, y + AH * 2 / 3)
        c.line_to(x, y + AH)
        c.move_to(x + AW / 2, y + AH * 2 / 3)
        c.line_to(x + AW, y + AH)
        c.stroke()
        # nền trắng sau tên tác nhân để đường nối đi ngang không cắt qua chữ
        tw = text_w(lab, F_ACT, True)
        c.set_source_rgb(1, 1, 1)
        c.rectangle(x + AW / 2 - tw / 2 - 2, y + AH + 3, tw + 4, F_ACT * 1.25)
        c.fill()
        draw_text_center([lab], x + AW / 2, y + AH + 13, F_ACT, bold=True)

    surf.write_to_png(path)


if __name__ == "__main__":
    out_dir = sys.argv[1] if len(sys.argv) > 1 else "."
    os.makedirs(os.path.join(out_dir, "usecase"), exist_ok=True)
    os.makedirs(os.path.join(out_dir, "png"), exist_ok=True)
    xml = ('<mxfile host="app.diagrams.net" pages="6">'
           + "".join(pg.xml(f"uc{i}") for i, pg in enumerate(pages)) + "</mxfile>")
    with open(os.path.join(out_dir, "usecase.drawio"), "w", encoding="utf-8") as f:
        f.write(xml)
    for i, pg in enumerate(pages):
        base = f"{i}{0}-{pg.slug}".replace("00-", "00-")
        stem = f"{i:02d}-{pg.slug.replace('_', '-')}"
        with open(os.path.join(out_dir, "usecase", stem + ".puml"), "w", encoding="utf-8") as f:
            f.write(to_puml(pg))
        with open(os.path.join(out_dir, "usecase", stem + ".mmd"), "w", encoding="utf-8") as f:
            f.write(to_mmd(pg))
        try:
            render_png(pg, os.path.join(out_dir, "png", f"usecase_{pg.slug}.png"))
        except ImportError:
            print("(bỏ qua PNG: chưa cài cairocffi – pip install cairocffi)")
    print("ok:", len(pages), "trang")
