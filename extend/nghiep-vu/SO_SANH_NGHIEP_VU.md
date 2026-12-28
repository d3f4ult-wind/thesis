# So nghiệp vụ: khách cần gì, bản của bạn ấy đang làm gì, sửa lại thế nào

> Viết ngày 27/12/2026. So bản của bạn ấy (nhánh `main`, commit `f8022dc`) với nghiệp vụ đã chốt với khách và thầy (nhánh `backup`, `design/NGHIEP_VU.md`).
>
> Cột **"Đã thử"**: mình chạy đúng code của bạn ấy (PostgreSQL 16, Redis, kho ảnh), gọi API thật rồi ghi lại máy trả gì. Không phải đọc code rồi đoán.
>
> Ký hiệu nguồn: **PV-n** là câu phỏng vấn số n · **GY-n** là góp ý của chủ quán sau buổi demo · **Dnn** là quyết định trong `design/decisions.md` (nhánh `backup`).

## 0. Nói ngắn gọn

Bạn ấy làm phần khung rất tốt: code gọn, chia lớp rõ, giao diện đẹp, có thêm nhập Excel, đọc ảnh bằng AI, thống kê nhiều kiểu.
Chỗ lệch là **nghiệp vụ tiền và kho**, vì bạn ấy không ngồi cùng lúc mình hỏi khách. Ba chỗ nặng nhất:

1. **Bán 2,5 m² gạch, máy lặng lẽ ghi thành 2 m².** Không báo lỗi gì. Mỗi đơn mất nửa mét.
2. **Khách trả thiếu thì không có chỗ ghi.** Đơn chỉ có "Đã thanh toán", mà quán có khách đặt cọc và khách nợ (PV-11).
3. **Đơn đã bán rồi vẫn sửa được, xoá được, ghi lùi ngày được.** Sổ sách như vậy thì không ai tin.

Phần dưới liệt kê đủ. Cách sửa: giữ cấu trúc và giao diện của bạn ấy, chỉ thay luật ở những chỗ lệch.

---

## 1. Sai tiền, sai kho (phải sửa trước tiên)

| # | Khách cần | Bản bạn ấy (đã thử) | Sửa thành |
|---|---|---|---|
| A1 | Gạch bán theo m², ống bán theo mét nên số lượng có phần lẻ (PV-1) | Gửi 2,5 → máy lưu **2**, không báo | Số lượng tối đa 2 số lẻ (`NUMERIC(12,2)`). Gửi 2,555 thì báo lỗi chứ không tự cắt |
| A2 | Trả đủ, đặt cọc, hoặc nợ (PV-11) | Chỉ có "Đã thanh toán". Không có số tiền khách trả | Đơn có tổng tiền, đã trả, còn nợ. Tình trạng tự tính từ hai con số, không ai bấm chọn được |
| A3 | Tiền mặt hoặc chuyển khoản (PV-10) | Không có | Thêm hình thức thanh toán |
| A4 | Mất mạng bấm lại không được ra hai đơn (D28) | Gửi 2 lần → ra **DH000003 và DH000004**, kho trừ hai lần | Mỗi giỏ một mã. Bấm bao nhiêu lần cũng một đơn |
| A5 | Giảm giá là bớt tiền cho khách (PV-9) | Nhân viên gửi giảm giá **−1.000.000** → lưu được, đơn tự tăng thêm 1 triệu | Giảm giá từ 0 tới đúng bằng tiền hàng. Chặn ở giao diện, ở máy chủ và ở cả database |
| A6 | Đơn đã bán là chứng từ, sai thì huỷ rồi lập lại (D18) | Chủ sửa đơn đã thanh toán về **0 đồng** được, xoá hẳn được. Xoá xong mã đơn bị đơn sau **dùng lại** | Bỏ sửa đơn, bỏ xoá đơn. Chỉ còn thu nợ và huỷ |
| A7 | Đơn ghi đúng lúc bán | Nhân viên gửi đơn ngày **01/01/2020** → lưu được | Bỏ ô ngày tạo đơn. Giờ lấy theo máy chủ |
| A8 | Tồn kho phải luôn đúng, lệch thì tìm được vì sao (PV-12, D10) | Xoá phiếu tồn đầu của vòi sen → tồn từ 3 thành **−2**, không còn dấu vết trong sổ kho | Sổ kho chỉ thêm dòng, không sửa, không xoá. Database chặn luôn |
| A9 | Huỷ đơn thì hàng quay lại kho | Có cộng lại, nhưng bằng cách **xoá** dòng xuất cũ | Ghi thêm một dòng "Huỷ đơn +2". Nhìn sổ thấy đủ: bán rồi huỷ |
| A10 | Thấy hết hàng ngay lúc lập đơn (PV-13, 24, ưu tiên số 1) | Tồn 0 vẫn bán 3 cái, máy không hỏi gì | Hiện danh sách món thiếu. Người bán chọn sửa đơn, hoặc "Vẫn bán" nếu hàng có thật trên kệ |
| A11 | Kiểm kê không được đè lên số vừa đổi (D29) | So số cũ ở **trình duyệt**, rồi mới gửi lệnh nhập/xuất. Giữa hai bước có người bán là lệch | Gửi số đếm và số đang thấy trong một lần. Máy chủ khoá sản phẩm rồi mới so |

## 2. Khách yêu cầu mà bản bạn ấy chưa có

| # | Khách cần | Bản bạn ấy | Thêm vào |
|---|---|---|---|
| B1 | Biết ai bán: "Bố", "Mẹ", "Con gái" (PV-2) | Chỉ có số điện thoại | Tài khoản có tên, đơn và phiếu ghi tên |
| B2 | Một máy tính ba người dùng, đông khách không đăng xuất liên tục được (D15) | Phải đăng xuất, đăng nhập lại | Đổi người bằng mã PIN. Gõ sai 5 lần thì khoá |
| B3 | Tên, SĐT khách trên đơn | Không có | Thêm hai ô, không bắt buộc |
| B4 | Thương lượng giá từng món (PV-9) | Giảm giá từng dòng, không sửa được đơn giá | Sửa thẳng đơn giá. Vẫn lưu giá niêm yết để biết đã bớt bao nhiêu |
| B5 | Thu nợ, lọc đơn còn nợ (PV-11) | Không có | Nút Thu nợ, bộ lọc "Còn nợ". Nhân viên chỉ thu thêm, chỉ chủ sửa giảm và phải ghi lý do |
| B6 | Nhà phân phối, giá nhập (PV-15) | Không có nhà phân phối. Phiếu nhập từng món một, không có giá nhập | Phiếu nhập nhiều dòng, chọn nhà phân phối, gõ giá nhập. Lưu xong giá nhập của sản phẩm đổi theo |
| B7 | Nhắc món sắp hết (PV-18) | Có bảng cảnh báo trong Thống kê | Giữ, và cho nhân viên thấy ở trang Kho |
| B8 | Hàng bán chậm 30 ngày (PV-18) | Không có | Thêm bảng hàng bán chậm, kèm số vốn đang đọng |
| B9 | Xuất sổ doanh thu mẫu S1a-HKD để kê khai thuế (PV-22, 23) | Có xuất Excel 9 trang thống kê, không đúng mẫu thuế | Thêm nút xuất sổ S1a-HKD. File 9 trang của bạn ấy vẫn giữ |
| B10 | In hoá đơn, có tiền bằng chữ (GY-2, GY-4) | Không có | Trang in A4, A5, giấy cuộn 80 và 58 mm |
| B11 | Che giá nhập, bấm từng món mới hiện (GY-3 và góp ý 26/12) | Giá vốn hiện thẳng | Che sẵn. Bấm ô nào hiện ô đó, 30 giây tự che |
| B12 | Tìm không dấu: gõ "voi sen" ra "Vòi sen" (D35) | "voi sen" → **0 kết quả** | Bỏ dấu cả hai bên rồi mới so, "đ" coi như "d" |
| B13 | Nhân viên xem đơn, thu nợ, nhập hàng, in hoá đơn (D15) | Nhân viên chỉ có trang bán hàng. Mở đơn vừa bán cũng bị từ chối | Mở các trang đó cho nhân viên, ẩn phần doanh thu và giá nhập |
| B14 | Cho khách xem mẫu qua ảnh, chưa cần vào kho lấy hàng (GY-1) | Có ảnh nhưng chỉ hiện nhỏ bằng ngón tay (40 px), bấm vào không lớn lên. Ảnh chụp điện thoại quá 5 MB thì bị từ chối | Bấm vào ảnh là mở gần kín màn hình. Ảnh nặng tự thu nhỏ trước khi gửi |

## 3. Hiểu nhầm ý khách

| # | Ý của khách | Bạn ấy hiểu là | Sửa thành |
|---|---|---|---|
| C1 | "Xác nhận đơn" là chốt với **người mua**, để họ không bỏ đi giữa chừng (D18) | Nhân viên lưu đơn "Chờ xác nhận", **quản lý** duyệt sau | Bỏ bước duyệt. Giỏ đang làm dở tự nhớ trên máy, tải lại trang không mất |
| C2 | Tồn tối thiểu là mức để **nhắc** nhập hàng (D17) | Mức để **chặn** bán | Đổi tên thành "Ngưỡng sắp hết". Chỉ nhắc, không chặn |
| C3 | Không cần cảnh báo hàng đầy (D17) | Có tồn tối đa, chặn nhập khi vượt | Bỏ |
| C4 | Mỗi món một đơn vị, không quy đổi (D07) | Có tỷ lệ quy đổi (1 thùng = 24 cái) nhưng lúc bán không hề dùng tới | Bỏ tỷ lệ quy đổi, để không ai tưởng máy tự đổi. Đơn vị in lên đơn và hoá đơn |
| C5 | Quản trị viên chỉ lo tài khoản, **không xem doanh thu** (D15) | Quản trị viên tự thêm mình làm quản lý cửa hàng, xem được hết doanh thu | Tài khoản quản trị không vào cửa hàng được |
| C6 | Chủ quán cũng đứng bán | Có vai trò Quản lý mà thiếu Bán hàng thì không lập đơn được | Chủ làm được mọi việc của nhân viên |

## 4. Bảo mật

| # | Vấn đề | Đã thử | Sửa thành |
|---|---|---|---|
| S1 | Tài khoản quản trị có sẵn `0987654321 / 123456` nằm trong code | Đăng nhập được ngay | Tài khoản đầu tiên lấy từ file cấu hình. Chạy thật mà mật khẩu yếu thì app không khởi động |
| S2 | Không giới hạn gõ sai mật khẩu | Sai 12 lần liên tiếp vẫn thử tiếp được | Sai 5 lần khoá 5 phút, rồi 15 phút, 1 giờ, 24 giờ (D30) |
| S3 | Trang web lạ gọi được API kèm cookie của mình | Trang `https://trang-la.example` được trả lời **cho phép** | Chỉ nhận đúng địa chỉ giao diện. Cookie `SameSite=Strict` |
| S4 | Nhân viên xem được giá nhập qua API | Có, trả đủ `cost_price` | Máy chủ không gửi giá nhập cho nhân viên |
| S5 | Nhật ký thao tác xoá được | Xoá 24 dòng, còn 0 | Bỏ chức năng xoá, database cũng chặn (D32) |
| S6 | Quản trị viên bấm xoá cửa hàng là mất hết đơn, kho, nhật ký | Đúng, về 0 cả ba | Cửa hàng đã có dữ liệu thì không xoá được |
| S7 | Xoá hẳn sản phẩm đã từng bán | Xoá được, sổ kho của nó mất theo | Đổi thành "Ngừng kinh doanh", khôi phục lại được |
| S8 | Mật khẩu 6 ký tự, `123456` cũng nhận | Đúng | Từ 8 ký tự, chặn loại dễ đoán (D31) |
| S9 | Trang mô tả API (Swagger) mở cho mọi người | Mở được, không cần đăng nhập | Tắt khi chạy thật |
| S10 | Gói gửi lên tới 50 MB | Theo cấu hình | Giảm còn vừa đủ cho 5 ảnh |

## 5. Bạn ấy làm thêm, giữ lại

Khách chưa hỏi, nhưng có ích và không trái luật nào ở trên:

- **Nhập Excel**, xem lại và sửa lỗi rồi mới lưu. Lúc đầu quán có vài trăm món, gõ tay mất mấy ngày.
- **Đọc ảnh danh sách hàng bằng AI (Gemini)**. Cũng qua bước xem lại, AI không tự ghi vào kho.
- **Nhiều cửa hàng** trong một hệ thống. Quán chỉ có một, nên vào thẳng cửa hàng đó, khỏi chọn.
- **Biến thể** (gạch 60x60, 80x80). Mỗi biến thể vẫn là một sản phẩm có mã, giá, tồn riêng, đúng ý D16, chỉ gom lại cho dễ nhìn.
- **Thống kê theo giờ, theo ngày trong tuần, theo nhóm hàng**. Chỉ chủ xem.
- **Ảnh để ở MinIO, vé đăng nhập để ở Redis**. Khác cách của mình nhưng chạy tốt.

## 6. Kết quả

Sửa xong hết 41 mục A, B, C, S ở trên (27/12/2026, riêng B14 sửa ngày 28/12/2026). Mỗi mục sửa ở file nào, thử bằng cách nào thì xem `extend/NHAT_KY_SUA_DOI.md`, dùng đúng các số A1, B2, S3… như ở đây.

Bảng ở trên giữ nguyên để làm bằng chứng "trước khi sửa thì thế nào". Muốn biết app **bây giờ** chạy ra sao thì đọc `NGHIEP_VU.md` cùng thư mục.
