# Giải thích nghiệp vụ: app làm gì, vì sao làm như vậy

> **File này để học.** Đọc từ trên xuống là hiểu được cả dự án, không cần biết Java trước. Dùng khi ôn bảo vệ, hoặc khi bàn giao cho người khác.
>
> **Khác gì `NGHIEP_VU.md`?** File kia là bản luật đầy đủ, mỗi luật có mã số (INV-01, mục 6.8…), để tra khi sửa code. File này kể lại bằng lời thường, đi theo việc thật ở quán.
>
> Số liệu ở phần 3 là số thật: chạy app với database trống, làm lần lượt từng việc, rồi chép lại đúng những dòng database vừa đổi (26/12/2026).

## Mục lục

- [0. "Nghiệp vụ" là gì](#0-nghiệp-vụ-là-gì)
- [1. Chuyện của quán](#1-chuyện-của-quán)
- [2. Bản đồ: trang, quyền, database](#2-bản-đồ-trang-quyền-database)
- [3. Một ngày ở quán, xem database đổi thế nào](#3-một-ngày-ở-quán-xem-database-đổi-thế-nào)
- [4. Từng nghiệp vụ, giải thích kỹ](#4-từng-nghiệp-vụ-giải-thích-kỹ)
- [5. Các câu "tại sao" gặp ở khắp nơi](#5-các-câu-tại-sao-gặp-ở-khắp-nơi)
- [6. Muốn đổi một thứ thì sửa ở đâu](#6-muốn-đổi-một-thứ-thì-sửa-ở-đâu)
- [7. Những chỗ làm đơn giản đi và hạn chế đã biết](#7-những-chỗ-làm-đơn-giản-đi-và-hạn-chế-đã-biết)
- [8. Tự kiểm tra](#8-tự-kiểm-tra)

Đọc lần đầu: đi từ phần 0 tới phần 3. Trước khi bảo vệ: đọc phần 4 và 5, rồi tự trả lời phần 8.

---

## 0. "Nghiệp vụ" là gì

Lấy một chuyện ở quán: *cô bán hàng bán 2 cái ấm, vậy trong kho phải bớt đi 2 cái*. Chuyện này có từ hồi quán còn ghi sổ tay, chẳng liên quan gì tới máy tính. Mỗi câu kiểu "khi … thì phải …" như vậy của quán là một nghiệp vụ. Viết app là dạy cho máy làm đúng những câu đó.

Vậy khi thầy cô hỏi "nghiệp vụ của em là gì", thầy cô đang hỏi: quán làm ăn thế nào, em có hiểu không, app có làm đúng như vậy không. Chưa hỏi tới Java hay MySQL.

Bốn câu dưới đây hay bị trộn vào nhau:

| Câu | Loại | Cách nhận ra |
|---|---|---|
| Bán 2 cái ấm thì kho bớt 2 cái | Nghiệp vụ | Bỏ máy tính đi, quán vẫn phải làm vậy |
| Khách trả trước một phần, phần còn lại ghi nợ | Nghiệp vụ | Như trên |
| Mỗi lần tồn thay đổi thì ghi thêm một dòng vào bảng `stock_movement` | Cách làm | Là cách mình chọn để câu đầu tiên luôn đúng. Chọn cách khác cũng được, miễn kho vẫn đúng |
| Dùng Spring Boot và MySQL | Công cụ | Đổi sang thứ khác thì quán vẫn bán hàng như cũ |

File này nối cả ba loại lại với nhau: **chuyện của quán → bấm ở trang nào → database đổi gì → vì sao chọn cách đó**.

Muốn tìm nhanh:

| Đang thắc mắc | Đọc mục |
|---|---|
| Trang này bấm sang trang nào? | 2.1 |
| Làm ở trang này thì trang khác và database đổi gì? | 2.2 |
| Ai được làm gì? | 2.3 |
| Bảng này để làm gì, bỏ đi có sao không? | 2.4 |
| Bấm một nút thì đi qua những file nào? | 2.5 |
| Vì sao dưới ô tiền có dòng chữ "ba trăm hai mươi nghìn đồng"? | 4.16 |
| Vì sao không cho xoá hẳn sản phẩm? | 5.1 |
| Hai người cùng bán cái cuối cùng thì sao? | 5.3 |
| Muốn sửa một chỗ thì mở file nào? | 6 |

---

## 1. Chuyện của quán

Quán của gia đình, bán đồ điện nước, máy lọc nước, bếp từ, điện lạnh, đồ gia dụng, thiết bị vệ sinh và gạch. Bố, mẹ và con gái thay nhau đứng bán. Trước đây ghi sổ tay, mỗi nhóm hàng một quyển.

Chuyện bực nhất: khách hỏi mua, hai bên chốt giá xong, vào kho tìm mới biết hết hàng. Quán từng mua phần mềm Sapo rồi bỏ, vì nhiều chức năng quá, cả nhà chỉ một người dùng được.

Từ đó ra hai câu mà mọi thứ trong app đều quay về:

1. **Số tồn trong máy phải đúng với hàng ngoài kho.**
2. **Phải dễ dùng hơn Sapo.**

Gặp chỗ nào thấy "sao phải làm cầu kỳ thế", thường là vì câu 1. Gặp chỗ nào thấy "sao không làm thêm cái này", thường là vì câu 2.

| Chuyện thật ở quán | App làm theo thế nào |
|---|---|
| Chốt giá xong mới biết hết hàng | Trang Bán hàng hiện sẵn số tồn của từng món, trước khi bấm chọn |
| Khách quen hay được bớt | Sửa được đơn giá từng món, và giảm được cả đơn |
| Khách đặt cọc, hoặc lấy hàng trước trả tiền sau | Đơn có ba tình trạng: trả đủ, đặt cọc còn nợ, nợ hết. Thu nốt lúc nào cũng được |
| Gạch bán theo mét vuông, ống bán theo mét | Số lượng cho nhập số lẻ, ví dụ 3,5 m² |
| Cả nhà dùng chung một máy ở quầy, đông khách không ngồi gõ mật khẩu được | Đổi người bằng mã PIN 4–6 số |
| Ai cũng đi giao hàng | Mọi trang dùng được trên điện thoại |
| Không muốn người ngoài biết doanh thu | Nhân viên không vào được trang Báo cáo |
| Khách đứng ngay cạnh màn hình | Giá nhập bị che, bấm mới hiện |
| Phải có sổ doanh thu để kê khai thuế | Tải được file Excel theo mẫu S1a-HKD |
| Bố mẹ lớn tuổi, số tiền dài dễ gõ thừa hoặc thiếu số 0 | Chữ to; ô tiền tự chấm hàng nghìn và đọc số tiền bằng chữ ngay dưới ô |

**Thầy cô có thể hỏi:** *đề tài tên là "vật liệu xây dựng" mà quán bán cả bếp từ, ấm siêu tốc?* Quán bán gạch ốp lát, thiết bị vệ sinh, vật tư điện nước cho người làm nhà, và bán kèm đồ gia dụng vì khách làm nhà xong thường mua luôn. Người ta vẫn gọi chung là cửa hàng vật liệu xây dựng, điện nước. Trong app, nhóm hàng do quán tự đặt nên bán thêm loại gì cũng quản lý được.

---

## 2. Bản đồ: trang, quyền, database

### 2.1. Trang nào bấm sang trang nào

```mermaid
flowchart TD
  LOGIN["Đăng nhập<br/>login.html"]
  SALE["Bán hàng<br/>index.html"]
  PROD["Sản phẩm<br/>products.html"]
  INV["Kho<br/>inventory.html"]
  ORD["Đơn hàng<br/>orders.html"]
  REP["Báo cáo<br/>reports.html"]
  BILL["Hoá đơn để in<br/>invoice.html"]
  ADMIN["Quản lý tài khoản<br/>admin.html"]

  LOGIN -->|"CHỦ, NHÂN VIÊN"| SALE
  LOGIN -->|"ADMIN"| ADMIN
  SALE <-->|"thanh menu"| PROD
  SALE <-->|"thanh menu"| INV
  SALE <-->|"thanh menu"| ORD
  SALE <-->|"thanh menu, chỉ CHỦ"| REP
  SALE -->|"lưu đơn xong, bấm In hóa đơn"| BILL
  ORD -->|"mở một đơn, bấm In hóa đơn"| BILL
```

Bốn trang Sản phẩm, Kho, Đơn hàng, Báo cáo cũng bấm thẳng sang nhau được, vì thanh menu có ở mọi trang. Hình chỉ vẽ từ Bán hàng cho đỡ rối.

| Trang | Ai vào được | Vào bằng cách nào | Từ đây đi đâu |
|---|---|---|---|
| Đăng nhập | Ai cũng mở được | Mở app khi chưa đăng nhập; hết hạn đăng nhập; bấm Đăng xuất | Đăng nhập xong vào Bán hàng. Là ADMIN thì được chuyển sang Quản lý tài khoản |
| Bán hàng | CHỦ, NHÂN VIÊN | Trang đầu tiên sau khi đăng nhập | Lưu đơn xong hiện nút **In hóa đơn**, bấm thì mở trang hoá đơn ở thẻ mới của trình duyệt |
| Sản phẩm | CHỦ. NHÂN VIÊN chỉ xem | Thanh menu | Có 3 thẻ: Sản phẩm, Nhóm hàng, Nhà phân phối |
| Kho | CHỦ. NHÂN VIÊN không có thẻ Kiểm kê | Thanh menu | Ở thẻ **Hàng sắp hết**, bấm **Nhập hàng** ở một dòng thì nhảy sang thẻ Nhập hàng, món đó đã nằm sẵn trong phiếu |
| Đơn hàng | CHỦ, NHÂN VIÊN | Thanh menu | Bấm một đơn thì mở chi tiết: thu tiền, in hoá đơn; riêng CHỦ có thêm huỷ đơn, sửa số đã trả, xem lịch sử thao tác |
| Báo cáo | Chỉ CHỦ | Thanh menu | 5 thẻ: Doanh thu, Bán chạy, Bán chậm, Lợi nhuận gộp, Nhật ký |
| Quản lý tài khoản | Chỉ ADMIN | ADMIN đăng nhập là vào thẳng đây | ADMIN không có trang nào khác |
| Hoá đơn | CHỦ, NHÂN VIÊN | Nút In hóa đơn ở hai trang trên | Bấm Đóng thì đóng thẻ, quay về trang đang dùng |

Ba trường hợp đặc biệt:

- **Đổi người bằng PIN** ở trang nào thì tải lại đúng trang đó. Riêng đang ở Báo cáo mà đổi sang nhân viên thì bị đưa về Bán hàng.
- **Gõ thẳng địa chỉ** một trang mình không được vào (nhân viên gõ `/reports.html`) thì bị đưa về Bán hàng. Kể cả khi cố xem được cái khung trang, trong đó cũng không có số nào, vì số liệu do máy chủ trả và máy chủ từ chối.
- **Hết hạn đăng nhập** khi đang ở bất kỳ trang nào thì về trang Đăng nhập.

### 2.2. Làm ở trang này thì trang khác đổi gì

Điều quan trọng nhất cần nhớ: **các trang không gửi gì cho nhau**. Trang nào cũng chỉ nói chuyện với máy chủ, còn máy chủ thì ghi vào database và đọc từ database.

```mermaid
flowchart LR
  A["Mẹ, máy ở quầy<br/>trang Sản phẩm"] -->|"1. lưu món mới"| S["Máy chủ<br/>Spring Boot"]
  S -->|"2. ghi 1 dòng"| D[("MySQL<br/>bảng product")]
  B["Tí, điện thoại<br/>trang Bán hàng"] -->|"3. tìm chữ 'ấm'"| S
  D -->|"4. đọc ra"| S
  S -->|"5. trả danh sách, có món mới"| B
```

Mẹ thêm "Ấm siêu tốc" ở trang Sản phẩm thì máy chủ ghi một dòng vào bảng `product`. Tí đang ở ngoài đường, mở trang Bán hàng trên điện thoại, gõ "ấm"; máy chủ đọc bảng `product`, thấy dòng Mẹ vừa thêm và trả về. Trang Sản phẩm không hề "báo" cho trang Bán hàng.

Từ đó suy ra một chuyện hay bị hỏi: trang đang mở sẵn trên máy khác **không tự cập nhật**. Tí mở trang Bán hàng từ trước lúc Mẹ sửa giá thì vẫn thấy giá cũ, cho tới khi tìm lại hoặc tải lại trang. Vì vậy lúc bấm lưu, máy chủ luôn xem lại số liệu thật trong database chứ không tin số trên màn hình (mục 5.5 và 5.6).

| Làm việc gì, ở trang nào | Bảng bị đổi | Trang khác sẽ thấy |
|---|---|---|
| Sản phẩm: thêm món | `product`; có nhập tồn đầu kỳ thì thêm `stock_movement` | Bán hàng và Nhập hàng tìm ra món đó. Tồn thấp hơn ngưỡng thì hiện luôn ở Kho → Hàng sắp hết |
| Sản phẩm: đổi giá bán | `product`, `activity_log` | Bán hàng: giỏ mới dùng giá mới. Đơn cũ không đổi. Báo cáo → Nhật ký có thêm một dòng |
| Sản phẩm: ngừng kinh doanh | `product` (cột `active` thành 0), `activity_log` | Bán hàng và Nhập hàng không tìm thấy nữa. Đơn cũ vẫn còn đủ tên và giá |
| Bán hàng: lưu đơn | `sales_order`, `sales_order_item`, `stock_movement`, `product` (cột tồn) | Đơn hàng có đơn mới. Kho: tồn giảm. Báo cáo: doanh thu tăng |
| Đơn hàng: thu tiền | `sales_order` (số đã trả, tình trạng), `activity_log` | Đơn hết nằm trong danh sách còn nợ. Doanh thu **không** đổi, vì đã tính từ lúc bán |
| Đơn hàng: huỷ đơn | `sales_order` (trạng thái, giờ huỷ), `stock_movement`, `product` (cột tồn), `activity_log` | Kho: tồn cộng lại. Báo cáo: doanh thu bớt đi |
| Kho: nhập hàng | `stock_receipt`, `stock_receipt_item`, `stock_movement`, `product` (tồn và giá nhập), `activity_log` | Bán hàng: tồn tăng. Báo cáo: lãi của các đơn bán **sau đó** tính theo giá nhập mới |
| Kho: kiểm kê | `stock_movement`, `product` (cột tồn), `activity_log` | Bán hàng thấy số tồn đúng |
| Quản lý tài khoản: tạo tài khoản | `account`, `seller`, `activity_log` | Hộp Đổi người có thêm tên. Đơn hàng: ô lọc Người bán có thêm tên |

Có vài thứ không nằm trong database mà nằm ngay trên máy đang dùng:

| Thứ gì | Nằm ở đâu | Vì sao |
|---|---|---|
| Giỏ hàng đang gõ | Ngăn lưu của trình duyệt (`localStorage`), tắt máy vẫn còn | Khách chưa chốt thì chưa có gì để ghi sổ. Lỡ bấm F5 thì giỏ vẫn còn. Bấm Đăng xuất thì xoá, vì trong giỏ có tên và SĐT khách |
| Vé vào cửa 15 phút (access token) | Ngăn lưu riêng của thẻ (`sessionStorage`), đóng thẻ là mất | Mỗi thẻ giữ vé của mình, đóng thẻ thì không để lại trên máy |
| Khổ giấy, cỡ chữ khi in | `localStorage` | Máy nào nối máy in nào thì nhớ trên máy đó |
| Địa chỉ khách gõ lúc in hoá đơn | Không lưu ở đâu | Đơn hàng không có cột địa chỉ, gõ chỉ để in lên giấy |

### 2.3. Ai được làm gì

| Việc | ADMIN (người dựng app) | CHỦ (bố, mẹ, con gái) | NHÂN VIÊN (người thuê) |
|---|:---:|:---:|:---:|
| Bán hàng, tra đơn, thu nợ, in hoá đơn | | ✔ | ✔ |
| Nhập hàng, xem hàng sắp hết | | ✔ | ✔ |
| Xem sản phẩm, nhóm hàng, nhà phân phối | | ✔ | ✔ |
| Thêm, sửa, ẩn sản phẩm / nhóm / nhà phân phối | | ✔ | |
| Kiểm kê, xem sổ kho trên giao diện | | ✔ | |
| Huỷ đơn, sửa giảm số khách đã trả | | ✔ | |
| Xem doanh thu, lợi nhuận, tải Excel | | ✔ | |
| Xem nhật ký thao tác về tiền và kho | | ✔ | |
| Tạo, khoá tài khoản, đặt lại mật khẩu và PIN | ✔ | | |
| Xem nhật ký tài khoản | ✔ | ✔ | |
| Xem nhật ký lỗi của app | ✔ | | |

**Vì sao ADMIN không bán hàng và không xem được doanh thu?** ADMIN là người dựng app, không phải người của quán. Việc của ADMIN chỉ là tạo tài khoản. Cho xem doanh thu là không cần thiết, mà chủ quán lại không muốn người ngoài biết.

**Vì sao chặn nhân viên huỷ đơn?** Huỷ đơn làm hàng quay lại kho và doanh thu bớt đi. Nếu ai cũng huỷ được thì có thể bán, nhận tiền mặt, rồi huỷ đơn và cất tiền.

**Chặn ở hai lớp.** Giao diện giấu nút đi, để màn hình gọn và đỡ bấm nhầm. Nhưng giấu nút không phải là chặn, vì người biết kỹ thuật có thể gọi thẳng máy chủ mà không cần nút. Chặn thật nằm ở máy chủ, trong file `SecurityConfig.java`. Thử lúc chạy kịch bản ở phần 3: Tí gọi thẳng địa chỉ xem doanh thu, máy chủ trả về

```
403  "Bạn không có quyền thực hiện chức năng này"  (mã FORBIDDEN)
```

### 2.4. 13 bảng trong database, mỗi bảng để làm gì

**Nhóm người**

| Bảng | Mỗi dòng là | Bỏ bảng này đi thì sao |
|---|---|---|
| `account` | Một tài khoản đăng nhập: SĐT, mật khẩu và PIN đã băm, vai trò | Không đăng nhập được, không phân quyền được |
| `seller` | Một cái tên người bán, ví dụ "Tí" | Đơn hàng không biết ai bán. Tách khỏi `account` vì hai thứ khác nhau: ADMIN có tài khoản mà không phải người bán, còn đơn hàng thì chỉ cần cái tên, không cần dính tới mật khẩu hay PIN |

**Nhóm hàng hoá**

| Bảng | Mỗi dòng là | Bỏ bảng này đi thì sao |
|---|---|---|
| `category` | Một nhóm hàng, ví dụ "Gạch ốp lát" | Không lọc nhanh được ở trang Bán hàng |
| `supplier` | Một nhà phân phối | Không biết món này lấy của ai, gọi số nào để đặt thêm |
| `product` | Một món hàng: tên, giá bán, giá nhập, **số tồn hiện tại**, ngưỡng sắp hết | Không có gì để bán |
| `product_image` | Ảnh của một món, tối đa một ảnh | Vẫn bán được, chỉ không có ảnh cho khách xem |

**Nhóm bán hàng**

| Bảng | Mỗi dòng là | Bỏ bảng này đi thì sao |
|---|---|---|
| `sales_order` | Một đơn: mã, giờ bán, người bán, khách, tổng tiền, đã trả bao nhiêu, còn hiệu lực hay đã huỷ | Mất sổ bán hàng |
| `sales_order_item` | Một món trong đơn: tên, số lượng, giá, thành tiền | Biết đơn bao nhiêu tiền nhưng không biết bán món gì |

**Nhóm kho**

| Bảng | Mỗi dòng là | Bỏ bảng này đi thì sao |
|---|---|---|
| `stock_receipt` | Một phiếu nhập: mã, ngày, nhà phân phối, tổng tiền | Không biết đã nhập hàng lúc nào |
| `stock_receipt_item` | Một món trong phiếu nhập | Không biết phiếu đó gồm những gì, giá bao nhiêu |
| `stock_movement` | **Một lần tồn thay đổi**: món nào, cộng hay trừ bao nhiêu, còn lại bao nhiêu, vì lý do gì | Tồn sai thì chịu, không biết sai từ lúc nào. Đây là "sổ kho" |

**Nhóm theo dõi**

| Bảng | Mỗi dòng là | Bỏ bảng này đi thì sao |
|---|---|---|
| `activity_log` | Một việc nhạy cảm đã làm: ai, lúc nào, đổi từ bao nhiêu thành bao nhiêu | Có người sửa giảm tiền khách trả mà không ai biết |
| `error_log` | Một lỗi bất ngờ của app, kèm mã lỗi dạng `E-7K3M9Q` | Người dùng báo "app bị lỗi", không biết tìm ở đâu |

Các bảng nối với nhau bằng số id. Ví dụ đơn số 1 ở phần 3: bảng `sales_order` ghi `seller_id = 2`, tra sang bảng `seller` thấy số 2 là Tí. Hai món của đơn nằm ở `sales_order_item`, cả hai dòng đều ghi `order_id = 1`. Hình vẽ đầy đủ: `design/diagram/erd.mmd`.

### 2.5. Bấm một nút thì đi qua những đâu

Lấy nút **Lưu & trừ kho** ở trang Bán hàng. Từ lúc bấm tới lúc hiện "Đã lưu đơn HD261226-00001":

| # | Đi qua | Làm gì | Không có thì sao |
|---|---|---|---|
| 1 | `frontend/js/sale.js`, hàm `submitOrder` | Xem ô tiền gõ đúng chưa, gom giỏ hàng thành một gói | Gõ sai vẫn gửi đi, người dùng phải đợi máy chủ trả lời mới biết |
| 2 | `frontend/js/api.js` | Dán "vé vào cửa" vào gói rồi gửi `POST /api/orders`. Vé hết hạn thì tự đổi vé mới rồi gửi lại | Cứ 15 phút người bán lại bị bắt đăng nhập |
| 3 | `middleware/RequestSizeFilter` | Gói nặng quá 1 MB thì trả lại ngay | Có người gửi gói khổng lồ làm máy chủ hết bộ nhớ |
| 4 | `middleware/JwtAuthFilter` | Xem vé thật hay giả, của ai; đọc lại tài khoản xem còn hoạt động không | Khoá tài khoản rồi mà người đó vẫn dùng tiếp |
| 5 | `config/SecurityConfig` | Người này có được gọi địa chỉ này không | Nhân viên xem được doanh thu |
| 6 | `controller/OrderController` | Nhận gói, xem thiếu trường nào, có số âm không | Đơn có số lượng −5 |
| 7 | `service/order/OrderService` | Tất cả luật bán hàng nằm ở đây (mục 4.7) | |
| 8 | `service/inventory/StockLedger` | Trừ tồn và ghi một dòng sổ kho | Tồn đổi mà không ai biết vì sao |
| 9 | `repository/…` | Đổi lời gọi Java thành câu SQL | |
| 10 | MySQL | Ghi thật. Có thêm các ràng buộc chặn lần cuối, ví dụ "đã trả không được lớn hơn tổng đơn" | Code lỡ sai ở trên thì số sai vào thẳng sổ |
| 11 | Quay ngược về `sale.js` | Hiện dải xanh "Đã lưu đơn…", xoá giỏ, tải lại số tồn | |

Hỏng ở bước nào thì `middleware/GlobalExceptionHandler` cũng đổi lỗi đó thành một câu tiếng Việt kèm mã, rồi trang hiện câu đó lên. Các việc khác (nhập hàng, thu nợ, huỷ đơn…) cũng đi đúng con đường này, chỉ khác tên file ở bước 1, 6, 7.

---

## 3. Một ngày ở quán, xem database đổi thế nào

Ba người trong chuyện:

- **Quản trị viên**: sinh viên làm app.
- **Mẹ**: chủ quán, vai trò CHỦ.
- **Tí**: người làm thuê, vai trò NHÂN VIÊN.

Cách đọc các bảng bên dưới: dòng có chữ **thêm** là dòng mới, dòng có mũi tên `→` là số cũ đổi thành số mới. Các cột không quan trọng (giờ tạo, id…) được lược bớt cho dễ nhìn.

### 3.1. Tạo tài khoản cho Mẹ và Tí

**Bấm:** Quản lý tài khoản → Tạo tài khoản. Nhập tên, SĐT, vai trò, mật khẩu, PIN.

| Bảng | Dữ liệu |
|---|---|
| `account` | thêm: phone = 0912000002, display_name = Mẹ, role_code = `010`, **seller_id = 1** |
| `seller` | thêm: #1 Mẹ |
| `activity_log` | thêm: Quản trị viên, Tạo tài khoản, Mẹ, "SĐT 0912000002, vai trò Chủ" |

Tạo tài khoản cho Tí cũng tương tự: `role_code = 001`, `seller_id = 2`.

Ba điều cần để ý:

- **Bấm một nút mà ba bảng có thêm dòng.** Tài khoản dùng để đăng nhập, còn người bán (`seller`) dùng để ghi tên lên đơn hàng. Tạo tài khoản CHỦ hoặc NHÂN VIÊN thì máy tự tạo luôn người bán cùng tên, để sau này bán hàng có tên mà ghi.
- **`role_code` là ba chữ số 0 và 1**, theo thứ tự ADMIN, CHỦ, NHÂN VIÊN. Số 1 nằm ở vị trí nào thì là vai trò đó: `100` là ADMIN, `010` là CHỦ, `001` là NHÂN VIÊN.
- **Mật khẩu không nằm trong database.** Cột `pw_hashed` chứa một chuỗi 60 ký tự kiểu `$2a$12$Kx…`, tạo ra từ mật khẩu nhưng không tính ngược lại được. Lúc đăng nhập, máy làm lại phép tính đó với chữ vừa gõ rồi so hai chuỗi. Người lấy được database cũng không đọc ra mật khẩu. PIN cũng lưu như vậy.

### 3.2. Mẹ thêm nhóm hàng và nhà phân phối

**Bấm:** Sản phẩm → thẻ Nhóm hàng → Thêm nhóm hàng; thẻ Nhà phân phối → Thêm nhà phân phối.

| Bảng | Dữ liệu |
|---|---|
| `category` | thêm: #1 Điện gia dụng, #2 Gạch ốp lát |
| `supplier` | thêm: #1 Điện máy Hoà Bình, SĐT 0243 888 999, Hà Nội |

Phải có nhóm hàng trước rồi mới thêm được sản phẩm, vì sản phẩm nào cũng phải thuộc một nhóm. Nhà phân phối thì không bắt buộc.

### 3.3. Mẹ thêm hai sản phẩm

**Bấm:** Sản phẩm → Thêm sản phẩm. Ấm siêu tốc: giá bán 320.000, giá nhập 272.000, ngưỡng sắp hết 3, tồn đầu kỳ 10. Gạch thẻ: giá bán 280.000 một m², giá nhập 205.000, ngưỡng 5, tồn đầu kỳ 20.

| Bảng | Dữ liệu |
|---|---|
| `product` | thêm: #1 Ấm siêu tốc 1.7L, sale_price = 320000, cost_price = 272000, **stock_qty = 10** |
| `stock_movement` | thêm: ấm, `OPENING`, **+10, còn 10**, "Tồn đầu kỳ khi tạo sản phẩm" |
| `product` | thêm: #2 Gạch thẻ ốp trang trí, sale_price = 280000, cost_price = 205000, **stock_qty = 20** |
| `stock_movement` | thêm: gạch, `OPENING`, **+20, còn 20** |

Số 10 cái ấm được ghi ở **hai nơi**: cột tồn của sản phẩm, và một dòng trong sổ kho. Ghi hai nơi là cố ý. Cột tồn để xem cho nhanh, còn sổ kho để biết vì sao lại có con số đó. Từ giờ trở đi hai nơi phải luôn khớp nhau.

### 3.4. Tí nhập thêm 5 cái ấm, giá nhập đã tăng lên 280.000

**Bấm:** Kho → Nhập hàng → tìm "ấm" → số lượng 5, giá nhập 280.000 → để nguyên dấu tích "Cập nhật giá nhập của sản phẩm theo giá nhập lần này" → Lưu phiếu nhập & cộng tồn kho.

| Bảng | Dữ liệu |
|---|---|
| `stock_receipt` | thêm: PN261226-00001, nhà phân phối #1, tổng 1.400.000 |
| `stock_receipt_item` | thêm: ấm, 5 cái, giá 280.000, thành tiền 1.400.000 |
| `stock_movement` | thêm: ấm, `RECEIPT`, **+5, còn 15**, thuộc phiếu nhập #1 |
| `product` #1 | stock_qty: 10 → **15**; cost_price: 272000 → **280000** |
| `activity_log` | thêm: Tí, Nhập hàng, PN261226-00001, "1 mặt hàng, tổng 1.400.000 đ" |

Mã phiếu đọc được: **PN** là phiếu nhập, **261226** là ngày 26/12/26, **00001** là số thứ tự.

### 3.5. Tí bán cho anh Tuấn, khách đặt cọc

Anh Tuấn mua 2 cái ấm, xin bớt còn 300.000 một cái, và 3,5 m² gạch. Tí giảm thêm 20.000 cho cả đơn. Anh Tuấn đưa trước 1.000.000 tiền mặt.

**Bấm:** Bán hàng → chọn ấm, sửa số lượng 2, sửa đơn giá 300.000 → chọn gạch, số lượng 3,5 → Giảm giá tổng đơn 20.000 → nhập tên, SĐT khách → Xác nhận đơn → Khách trả 1.000.000 → Lưu & trừ kho.

Tính tay trước để có cái mà so:

```
2 cái ấm   × 300.000 =    600.000
3,5 m² gạch × 280.000 =    980.000
Tiền hàng              = 1.580.000
Giảm giá               =    20.000
Phải trả               = 1.560.000
Khách đưa              = 1.000.000
Còn nợ                 =   560.000
```

| Bảng | Dữ liệu |
|---|---|
| `sales_order` | thêm: **HD261226-00001**, seller_id = 2 (Tí), Anh Tuấn, subtotal = 1580000, discount_amount = 20000, total_amount = 1560000, paid_amount = 1000000, payment_status = `PARTIAL`, status = `COMPLETED` |
| `sales_order_item` | thêm: "Ấm siêu tốc 1.7L", 2 cái, list_price = 320000, **unit_price = 300000**, cost_price = 280000, thành tiền 600000 |
| `sales_order_item` | thêm: "Gạch thẻ ốp trang trí", 3.5 m², list_price = 280000, unit_price = 280000, cost_price = 205000, thành tiền 980000 |
| `stock_movement` | thêm: ấm, `SALE`, **−2, còn 13**, đơn #1 |
| `stock_movement` | thêm: gạch, `SALE`, **−3.5, còn 16.5**, đơn #1 |
| `product` #1 | stock_qty: 15 → **13** |
| `product` #2 | stock_qty: 20 → **16.5** |

Bốn điều cần để ý:

- **Tí không phải chọn "người bán là Tí".** Máy lấy theo người đang đăng nhập, nên không ghi nhầm được.
- **Trạng thái `PARTIAL` (đặt cọc, còn nợ) là máy tự suy ra** từ hai con số 1.000.000 và 1.560.000. Người bán không chọn tay, nên không có chuyện đơn ghi "đã trả đủ" mà tiền lại thiếu.
- **Dòng đơn chép lại tên hàng và ba loại giá**: giá niêm yết 320.000, giá bán thật 300.000, giá nhập 280.000. Vì sao phải chép, xem bước 3.10.
- **Cột `status` khác cột `payment_status`.** `status` trả lời câu "đơn còn hiệu lực hay đã huỷ", `payment_status` trả lời câu "khách trả tiền tới đâu rồi". Đơn này còn hiệu lực (`COMPLETED`) nhưng chưa trả hết (`PARTIAL`).

### 3.6. Mạng chập chờn, Tí bấm lưu thêm lần nữa

Giả sử lúc Tí bấm lưu, máy chủ đã ghi xong nhưng đúng lúc đó điện thoại mất mạng, không nhận được câu trả lời. Tí tưởng chưa lưu nên bấm lần nữa.

| Bảng | Dữ liệu |
|---|---|
| (không bảng nào đổi) | Máy chủ trả lại đúng đơn HD261226-00001 đã lưu |

Vì sao máy biết đây là đơn cũ? Mỗi giỏ hàng có một mã ngẫu nhiên, gửi kèm mỗi lần bấm lưu. Máy chủ thấy mã này đã có trong bảng `sales_order` (cột `client_request_id`) thì trả lại đơn cũ chứ không tạo thêm. Không có mã này thì quán có hai đơn giống hệt nhau, kho bị trừ hai lần.

### 3.7. Chiều, anh Tuấn quay lại trả nốt 560.000

**Bấm:** Đơn hàng → Đơn còn nợ → mở đơn của anh Tuấn → Thu tiền → 560.000 → xác nhận.

| Bảng | Dữ liệu |
|---|---|
| `sales_order` #1 | paid_amount: 1000000 → **1560000**; payment_status: PARTIAL → **PAID** |
| `activity_log` | thêm: Mẹ, Thu thêm tiền, HD261226-00001, "Khách đã trả 1.000.000 đ → 1.560.000 đ" |

Không có đơn mới, kho không đổi, doanh thu cũng không đổi. Doanh thu đã tính đủ 1.560.000 từ lúc bán ở bước 3.5.

### 3.8. Một khách mua ấm rồi trả lại

Mẹ bán 1 cái ấm giá 320.000, khách chuyển khoản đủ. Một lúc sau khách mang trả, Mẹ huỷ đơn.

Lúc bán:

| Bảng | Dữ liệu |
|---|---|
| `sales_order` | thêm: HD261226-00002, người bán #1 (Mẹ), total_amount = 320000, `TRANSFER`, `PAID` |
| `sales_order_item` | thêm: ấm, 1 cái, 320000 |
| `stock_movement` | thêm: ấm, `SALE`, −1, còn 12 |
| `product` #1 | stock_qty: 13 → 12 |

Lúc huỷ (**Đơn hàng → mở đơn → Huỷ đơn**, phải xác nhận hai lần):

| Bảng | Dữ liệu |
|---|---|
| `sales_order` #2 | status: COMPLETED → **CANCELLED**; cancelled_at: trống → 26/12/2026 08:06 |
| `stock_movement` | thêm: ấm, `CANCEL_SALE`, **+1, còn 13**, "Huỷ HD261226-00002" |
| `product` #1 | stock_qty: 12 → **13** |
| `activity_log` | thêm: Mẹ, Huỷ đơn, "Tổng đơn 320.000 đ, khách đã trả 320.000 đ" |

Để ý: đơn số 2 **không bị xoá**, chỉ đổi trạng thái. Dòng `SALE −1` trong sổ kho cũng **không bị xoá**, mà có thêm một dòng `+1` để bù lại. Giống ghi sổ bằng bút mực: ghi nhầm thì viết thêm một dòng sửa, không tẩy dòng cũ. Nhờ vậy sau này vẫn xem được là đã từng bán rồi trả.

### 3.9. Cuối ngày Mẹ đếm kho, thấy 1 cái ấm vỡ vòi

Máy ghi 13 cái, đếm được 12 cái bán được.

**Bấm:** Kho → Kiểm kê & sổ kho → chọn ấm → Số đếm thực tế 12 → ghi chú "1 cái vỡ vòi" → Lưu kiểm kê.

| Bảng | Dữ liệu |
|---|---|
| `stock_movement` | thêm: ấm, `ADJUSTMENT`, **−1, còn 12**, "1 cái vỡ vòi" |
| `product` #1 | stock_qty: 13 → **12** |
| `activity_log` | thêm: Mẹ, Kiểm kê, "Tồn 13 → 12 cái, ghi chú: 1 cái vỡ vòi" |

Mẹ nhập số **đếm được** (12), không phải nhập số chênh lệch (−1). Máy tự trừ. Đếm được bao nhiêu gõ bấy nhiêu thì khó nhầm hơn là bắt người ta tự làm phép trừ rồi nhớ dấu âm.

### 3.10. Mẹ tăng giá bán ấm lên 350.000

| Bảng | Dữ liệu |
|---|---|
| `product` #1 | sale_price: 320000 → **350000** |
| `activity_log` | thêm: Mẹ, Đổi giá, "Giá bán 320.000 đ → 350.000 đ" |

Bây giờ mở lại đơn của anh Tuấn: vẫn ghi ấm 300.000 một cái, giá niêm yết lúc đó 320.000. Đây là lý do phải chép giá vào dòng đơn ở bước 3.5. Nếu dòng đơn chỉ ghi "món số 1" rồi lúc xem mới tra giá, thì hôm nay tăng giá, tất cả hoá đơn cũ và doanh thu tháng trước đều đổi theo.

### 3.11. Tối, Mẹ xem báo cáo

| Báo cáo | Máy hiện | Tính tay để kiểm |
|---|---|---|
| Doanh thu hôm nay | 1 đơn, 1.560.000 | Chỉ có đơn của anh Tuấn. Đơn số 2 đã huỷ nên không tính |
| Giá vốn | 1.277.500 | 2 × 280.000 + 3,5 × 205.000 = 560.000 + 717.500 |
| Lãi gộp | 282.500 (18,1%) | 1.560.000 − 1.277.500; lấy 282.500 chia 1.560.000 |
| Bán chạy theo số lượng | 1. Gạch 3,5 m²; 2. Ấm 2 cái | |

Xem báo cáo thì không bảng nào đổi. Báo cáo chỉ đọc đơn hàng rồi cộng lại, không có bảng "doanh thu" riêng. Có bảng riêng thì phải nhớ sửa nó mỗi khi bán, mỗi khi huỷ, quên một chỗ là báo cáo sai. Cộng lại từ đơn hàng thì lúc nào cũng khớp với đơn hàng.

### 3.12. Ẩn nhóm hàng, ngừng hợp tác nhà phân phối

Mẹ thử ẩn nhóm "Gạch ốp lát" trong khi còn gạch đang bán. Máy từ chối:

```
409  Nhóm "Gạch ốp lát" còn 1 sản phẩm đang kinh doanh. Hãy chuyển các sản phẩm đó
     sang nhóm khác hoặc ngừng kinh doanh chúng trước.   (mã CATEGORY_IN_USE)
```

Mẹ ngừng hợp tác "Điện máy Hoà Bình". Lần này máy cho làm, và báo còn 1 sản phẩm đang gắn với nhà phân phối này:

| Bảng | Dữ liệu |
|---|---|
| `supplier` #1 | active: 1 → **0** |

Hai việc nhìn giống nhau mà máy xử lý khác nhau. Lý do ở mục 4.3.

### 3.13. Tí thử làm việc không được phép

Tí gọi thẳng địa chỉ xem doanh thu, rồi gọi thẳng địa chỉ huỷ đơn số 1. Cả hai lần máy chủ trả `403 – Bạn không có quyền thực hiện chức năng này`, không bảng nào đổi.

### 3.14. Khoá sổ: cộng sổ kho có ra đúng số tồn không?

Toàn bộ sổ kho của ngày hôm đó:

| # | Món | Việc | Thay đổi | Còn lại | Thuộc |
|---|---|---|---:|---:|---|
| 1 | Ấm | Tồn đầu kỳ | +10 | 10 | |
| 2 | Gạch | Tồn đầu kỳ | +20 | 20 | |
| 3 | Ấm | Nhập hàng | +5 | 15 | PN261226-00001 |
| 4 | Ấm | Bán | −2 | 13 | HD261226-00001 |
| 5 | Gạch | Bán | −3,5 | 16,5 | HD261226-00001 |
| 6 | Ấm | Bán | −1 | 12 | HD261226-00002 |
| 7 | Ấm | Huỷ đơn | +1 | 13 | HD261226-00002 |
| 8 | Ấm | Kiểm kê | −1 | 12 | "1 cái vỡ vòi" |

Cộng cột Thay đổi của ấm: 10 + 5 − 2 − 1 + 1 − 1 = **12**, đúng bằng `product.stock_qty`. Gạch: 20 − 3,5 = **16,5**, cũng đúng.

Đây là cách chứng minh câu "tồn trong máy phải đúng". Muốn kiểm cả kho thì chạy câu SQL này, không ra dòng nào nghĩa là khớp hết:

```sql
SELECT p.name, p.stock_qty, SUM(m.quantity_change) AS cong_so_kho
FROM product p JOIN stock_movement m ON m.product_id = p.id
GROUP BY p.id, p.name, p.stock_qty
HAVING p.stock_qty <> SUM(m.quantity_change);
```

> Lưu ý: khớp với sổ kho nghĩa là **máy không tự tính sai**. Còn hàng thật ngoài kho có thể vẫn lệch (vỡ, mất, quên ghi phiếu nhập). Chỗ lệch đó chỉ có đếm tay mới biết, nên mới cần chức năng Kiểm kê.

---

## 4. Từng nghiệp vụ, giải thích kỹ

Mỗi mục đi theo cùng một thứ tự: chuyện thật ở quán → làm ở đâu trên app → máy làm gì → luật nào, bỏ luật đó đi thì hỏng thế nào → code nằm ở file nào → thầy cô có thể hỏi gì.

Đường dẫn code backend tính từ `backend/src/main/java/com/thesis/backend/`, giao diện tính từ `frontend/`.

### 4.1. Đăng nhập và ba vai trò

**Chuyện thật.** Người nhà xem được hết. Người thuê sau này chỉ bán hàng, không được biết doanh thu. Người dựng app cần vào để tạo tài khoản, nhưng không phải người của quán.

**Làm ở đâu.** Trang Đăng nhập. ADMIN tạo tài khoản ở trang Quản lý tài khoản. Quán không tự đăng ký được, vì trang đăng ký mở ra thì người lạ cũng đăng ký được.

**Máy làm gì khi bấm Đăng nhập:**

1. Xem SĐT này trên máy này có đang bị khoá vì gõ sai nhiều lần không.
2. Tìm tài khoản theo SĐT, băm mật khẩu vừa gõ rồi so với chuỗi đã lưu.
3. Đúng thì phát hai thứ:
   - **Vé 15 phút** (access token). Gọi máy chủ lần nào cũng phải đưa vé này ra. Trên vé chỉ có id tài khoản và một số đếm (dùng ở dòng "đổi mật khẩu" trong bảng dưới), không có tên, không có vai trò.
   - **Thẻ dài ngày** (refresh token, nằm trong cookie). Chỉ dùng để đổi vé mới khi vé cũ hết hạn. Dùng app đều thì thẻ được gia hạn thêm 7 ngày, nhưng tối đa 30 ngày là phải đăng nhập lại. Lúc đăng nhập không tích "Ghi nhớ đăng nhập" thì tắt trình duyệt là mất thẻ.

Người dùng không nhìn thấy chuyện đổi vé, app tự làm.

**Vì sao phải chia làm hai, không dùng một cái cho gọn?** Vé đi kèm mọi lần gọi nên dễ bị lộ hơn, vì vậy cho nó sống ngắn: lộ thì cũng chỉ dùng được tối đa 15 phút. Thẻ dài ngày thì cất kỹ hơn: JavaScript trên trang không đọc được, và trình duyệt chỉ gửi nó tới đúng địa chỉ `/api/auth/…`.

| Luật | Bỏ luật này đi thì sao |
|---|---|
| Mật khẩu từ 8 ký tự, không được là loại ai cũng đoán ra (`12345678`, `matkhau123`), không chứa SĐT của mình | Người lạ thử vài lần là vào được |
| Sai 5 lần thì khoá 5 phút. Sai tiếp thì khoá 15 phút, 1 giờ, 24 giờ | Viết chương trình thử hàng nghìn mật khẩu mỗi phút |
| Sai SĐT hay sai mật khẩu đều báo cùng một câu | Người dò biết được SĐT nào có tài khoản, rồi chỉ tập trung dò số đó |
| Vai trò và trạng thái khoá được đọc lại từ database ở **mỗi** lần gọi, không ghi trên vé | Khoá nhân viên lúc 10:00 mà tới 10:14 họ vẫn bán được |
| Đổi mật khẩu, đổi PIN hoặc bị khoá thì mọi máy đang đăng nhập tài khoản đó bị thoát (cột `session_version` tăng 1, vé và thẻ cũ mang số cũ nên bị từ chối) | Mất điện thoại, về nhà đổi mật khẩu rồi mà người nhặt được máy vẫn dùng tiếp |
| ADMIN không tự khoá mình, không khoá ADMIN cuối cùng | Không còn ai mở khoá cho ai được nữa |
| Chỉ đổi qua lại giữa CHỦ và NHÂN VIÊN, không nâng ai lên ADMIN bằng nút bấm | Bấm nhầm một cái là có thêm người toàn quyền tài khoản |
| Đổi tên hoặc khoá tài khoản thì người bán (`seller`) đổi theo | Góc màn hình ghi tên mới mà đơn hàng lại ra tên cũ |

**Code:** `service/auth/AuthService`, `service/auth/AttemptLimiter`, `service/account/AccountService`, `middleware/JwtAuthFilter`, `config/SecurityConfig`, `shared/encrypt/SecretRules`; giao diện `js/login.js`, `js/api.js`, `js/admin.js`.

**Thầy cô có thể hỏi:**

- *ADMIN không xem được doanh thu, nhưng giữ mật khẩu database thì vẫn đọc được mà?* Đúng. Phân quyền trong app chỉ chặn được người dùng app. Người giữ mật khẩu database về kỹ thuật vẫn mở bảng ra xem được, công ty nào cũng vậy. Chỗ này dựa vào trách nhiệm của người quản trị, em có ghi trong phần hạn chế.
- *Có người lấy cắp được vé thì sao?* Dùng được tối đa 15 phút. Nếu nghi ngờ thì đổi mật khẩu, vé đó hỏng ngay.

### 4.2. Đổi người bằng PIN

**Chuyện thật.** Quầy có một máy tính. Mẹ bán một lúc rồi con ra bán. Bắt đăng xuất rồi đăng nhập lại thì khách phải đợi, và rất dễ thành ra cả nhà dùng chung một tài khoản cho nhanh. Khi đó đơn nào cũng ghi một tên, cuối ngày thiếu tiền không biết hỏi ai.

**Làm ở đâu.** Góc trên mọi trang có "Đang bán: Mẹ". Bấm vào, chọn tên người mới, gõ PIN.

**Máy làm gì:**

1. So PIN vừa gõ với PIN của **người được chọn**, không phải của người đang dùng máy.
2. Đúng thì phát vé mới mang id người đó, và chuyển thẻ dài ngày của máy này sang tên người đó.
3. Tải lại trang. Giỏ hàng đang gõ dở vẫn còn, vì giỏ nằm ở trình duyệt chứ không gắn với người. Người bán ghi trên đơn là **người bấm lưu**.

| Luật | Bỏ luật này đi thì sao |
|---|---|
| Phải đang đăng nhập sẵn mới đổi người bằng PIN được | PIN chỉ có 4–6 số. Cho gõ PIN từ bất kỳ máy nào trên mạng thì dò ra rất nhanh |
| Sai 5 lần thì khoá PIN **của người bị thử**, đếm theo người đó chứ không theo máy | Dò trên máy này 4 lần rồi sang máy khác dò tiếp |
| Không cho đặt PIN kiểu `1111`, `1234` | Ai cũng thử mấy số đó đầu tiên |
| ADMIN không có PIN, không đổi sang ADMIN được | Từ máy ở quầy nhảy thẳng vào quyền quản lý tài khoản |
| PIN bị khoá thì vẫn đăng nhập bằng mật khẩu được, và đăng nhập đúng thì PIN mở lại | Có người cố tình gõ sai PIN của chủ là chủ không dùng được app |

**Code:** `AuthService.switchAccount`; giao diện `js/layout.js`.

**Thầy cô có thể hỏi:**

- *PIN 4 số chỉ có 10.000 khả năng, có an toàn không?* Một mình PIN thì không. Ở đây phải có hai lớp nữa: máy đó đã đăng nhập bằng mật khẩu từ trước, và sai 5 lần là bị khoá, càng sai càng khoá lâu. PIN dùng để biết **ai đang bán**, không dùng để thay mật khẩu.

### 4.3. Nhóm hàng và nhà phân phối

**Chuyện thật.** Quán bán nhiều loại hàng khác hẳn nhau và có thể thêm loại mới. Nhà phân phối thì có lúc đổi mối.

**Làm ở đâu.** Trang Sản phẩm, thẻ Nhóm hàng và thẻ Nhà phân phối. Chỉ CHỦ thêm, sửa, ẩn được.

**Vì sao nhóm hàng để quán tự tạo mà không cài sẵn 7 nhóm?** Cài sẵn trong code thì mỗi lần quán bán thêm một loại hàng lại phải gọi người viết app.

**Vì sao ẩn nhóm hàng thì bị chặn, còn ngừng nhà phân phối lại được?** Đây là chỗ hay bị hỏi (kịch bản ở bước 3.12).

| | Nhóm hàng | Nhà phân phối |
|---|---|---|
| Sản phẩm có bắt buộc phải có không | Có | Không |
| Dùng để làm gì hằng ngày | Lọc hàng ở trang Bán hàng | Biết lấy hàng ở đâu |
| Ẩn đi khi còn sản phẩm thì sao | Sản phẩm vẫn bán nhưng không thuộc nhóm nào trên màn hình, bấm nút nhóm nào cũng không thấy | Không sao. Thôi lấy hàng của họ, nhưng hàng đã nhập vẫn nằm trong kho và vẫn phải bán hết |
| App xử lý | **Chặn**, bảo chuyển hàng sang nhóm khác trước | **Cho**, báo còn bao nhiêu sản phẩm đang gắn. Sản phẩm giữ nguyên tên nhà phân phối cũ kèm chữ "(ngừng hợp tác)" |

Đã ngừng hợp tác thì không chọn được nhà phân phối đó cho sản phẩm mới hay phiếu nhập mới. Hợp tác lại thì bấm Khôi phục.

Hai nhóm hàng không được trùng tên. Nếu trùng với một nhóm đang ẩn, máy nói rõ là "đang bị ẩn, có thể khôi phục", để người dùng khỏi thắc mắc sao tên này không thấy đâu mà lại báo trùng.

**Code:** `service/catalog/CatalogService`; giao diện `js/products.js`.

### 4.4. Sản phẩm

**Chuyện thật.** Mỗi món cần biết: tên, bán bao nhiêu, nhập bao nhiêu, còn mấy cái, còn mấy cái thì phải đặt thêm.

**Làm ở đâu.** Trang Sản phẩm. CHỦ sửa được, NHÂN VIÊN chỉ xem và không thấy cột giá nhập.

**Không có ô để sửa số tồn.** Lúc tạo sản phẩm thì nhập được "Tồn đầu kỳ", sau đó thì thôi. Cố ý như vậy. Tồn chỉ được đổi bằng bốn việc: bán, huỷ đơn, nhập hàng, kiểm kê. Việc nào cũng để lại một dòng trong sổ kho. Nếu cho sửa thẳng con số thì có ngày tồn từ 20 thành 5 mà không ai biết vì sao.

**Đổi giá.** Đổi giá bán chỉ có tác dụng với đơn bán sau đó. Đơn cũ giữ giá cũ (bước 3.10). Mỗi lần đổi giá ghi một dòng vào nhật ký: ai đổi, từ bao nhiêu thành bao nhiêu.

**Mỗi món một đơn vị tính.** Gạch đã chọn m² thì luôn bán theo m². Muốn bán cả theo thùng thì tạo thêm một sản phẩm "Gạch thẻ (thùng)". Tương tự, cùng một mẫu gạch mà có cỡ 60x60 và 80x80 thì là hai sản phẩm. Làm vậy đơn giản hơn nhiều so với một sản phẩm có nhiều cỡ, và quán cũng chưa yêu cầu.

**Giá nhập bị che.** Bảng sản phẩm hiện `••••••` ở cột giá nhập:

- Bấm vào ô của **một món** thì chỉ món đó hiện giá. Bấm món khác thì món trước tự che lại.
- Bấm **Hiện hết** ở đầu cột thì hiện cả cột, dùng lúc vắng khách.
- Cả hai cách đều tự che lại sau 30 giây.

Lý do: khách hỏi bớt giá thì chủ cần liếc giá nhập xem bớt được tới đâu, mà lúc đó khách đang đứng cạnh. Hiện cả cột thì khách thấy luôn giá nhập của mọi món khác.

**Ảnh sản phẩm.** Không bắt buộc, mỗi món tối đa một ảnh. Ảnh chụp bằng điện thoại thường nặng vài MB nên trình duyệt thu nhỏ trước khi gửi, máy chủ chỉ nhận tới 1 MB. Máy chủ xem mấy byte đầu của file để biết có đúng là ảnh JPG, PNG, WEBP không, chứ không tin tên file, vì đổi tên `virus.exe` thành `anh.jpg` là việc ai cũng làm được. Ảnh cất ở bảng riêng `product_image`, để lúc tải danh sách vài trăm sản phẩm không phải đọc kèm mấy trăm tấm ảnh.

| Luật | Bỏ luật này đi thì sao |
|---|---|
| Sửa sản phẩm phải gửi kèm giá cũ đang thấy trên màn hình; giá trong database đã khác thì máy từ chối, bảo mở lại form | Mẹ mở form lúc 9:00. 9:05 Tí nhập hàng, giá nhập tăng lên 280.000. 9:10 Mẹ chỉ sửa cái tên rồi lưu, giá nhập quay về 272.000 mà không ai hay |
| Mã sản phẩm không bắt buộc, nhưng đã đặt thì không được trùng | Gõ mã ra hai món, bấm nhầm |
| Ngừng kinh doanh chứ không xoá | Đơn cũ có món đó sẽ hỏng (mục 5.1) |
| Kinh doanh lại thì nhóm hàng của nó phải đang hoạt động | Món đó quay lại nhưng không thuộc nhóm nào trên màn hình |

**Code:** `CatalogService`, `ProductImageService`, `entity/catalog/Product`; giao diện `js/products.js`.

### 4.5. Còn hàng, sắp hết, hết hàng

Mỗi món có một con số "ngưỡng sắp hết" do chủ quán tự đặt. Ví dụ ngưỡng là 3:

| Tồn | App hiện |
|---:|---|
| Trên 3 | Còn hàng |
| Trên 0, tới 3 | Sắp hết |
| 0 hoặc số âm | Hết hàng |

**Vì sao mỗi món một ngưỡng riêng?** Bóng đèn còn 10 cái là phải lo đặt, bếp từ còn 2 cái có khi bán cả tháng chưa hết. Một con số chung cho cả quán thì món này báo quá sớm, món kia báo quá muộn.

**Tình trạng không được lưu trong database.** Cứ mỗi lần xem, máy lấy tồn so với ngưỡng rồi trả lời. Lưu thêm cột "sắp hết" thì mỗi lần bán, nhập, huỷ, kiểm kê, đổi ngưỡng đều phải nhớ sửa cột đó, quên một chỗ là hiện sai.

Danh sách cảnh báo ở **Kho → Hàng sắp hết** xếp món ít nhất lên đầu, bấm **Nhập hàng** là sang phiếu nhập luôn.

**Code:** `Product.stockStatus()`, `ProductRepository.findLowStock`.

### 4.6. Giỏ hàng (đơn chưa lưu)

**Chuyện thật.** Khách chọn món, hỏi giá, đổi ý, thêm bớt, có khi bỏ đi luôn.

**Làm ở đâu.** Trang Bán hàng, cột bên phải (trên điện thoại thì ở dưới).

**Giỏ hàng chỉ nằm trên máy đang dùng, database chưa biết gì.** Trừ kho ngay từ lúc bỏ vào giỏ thì khách bỏ đi là phải nhớ cộng lại, quên là kho sai. Đến khi bấm **Lưu & trừ kho** mới ghi vào database.

Từ đó có vài điều cần biết:

- **Bỏ vào giỏ không phải là giữ hàng.** Còn 1 cái ấm, Mẹ và Tí cùng bỏ vào giỏ được. Ai lưu trước thì được, người sau bị báo thiếu hàng.
- Gõ số lượng nhiều hơn tồn thì giỏ hiện chữ "(vượt tồn!)" màu đỏ, nhưng chưa chặn. Lúc lưu mới hỏi.
- Bấm thêm một món đã có trong giỏ thì số lượng cộng 1, không tạo dòng thứ hai.
- Chủ đổi giá niêm yết trong lúc giỏ đang mở thì app **báo**, không tự đổi giá trong giỏ. Người bán có thể đã nói giá với khách rồi, máy tự đổi số tiền là rất phiền.
- Lỡ bấm F5 hoặc tắt trình duyệt thì giỏ vẫn còn.

**Code:** `js/sale.js` (các hàm `addToCart`, `saveDraft`, `restoreDraft`, `syncCartPrices`).

### 4.7. Xác nhận đơn: tính tiền, trừ kho

Đây là nghiệp vụ quan trọng nhất. Chỗ này sai thì vừa sai tiền vừa sai kho.

**Chuyện thật.** Khách đồng ý mua. Người bán tính tiền, thu tiền, đưa hàng, ghi sổ.

**Làm ở đâu.** Bán hàng → **Xác nhận đơn** → hộp Thanh toán: chọn tiền mặt hay chuyển khoản, gõ số khách trả → **Lưu & trừ kho**.

**Máy chủ làm gì,** theo đúng thứ tự trong hàm `OrderService.create`:

| Bước | Làm gì | Vì sao |
|---:|---|---|
| 0 | Mã của giỏ này đã lưu chưa? Rồi thì trả lại đơn cũ | Mất mạng, bấm lưu hai lần (bước 3.6) |
| 1 | Người bán là ai? Lấy từ tài khoản đang đăng nhập | Để người bán tự chọn thì có thể chọn nhầm, hoặc cố tình ghi tên người khác |
| 2 | Cộng số lượng theo từng món | Giỏ có hai dòng cùng một món 3 cái và 2 cái, tồn 4. Xét từng dòng thì dòng nào cũng đủ, cộng lại là 5 mới thấy thiếu |
| 3 | Khoá các món đó lại trong database, người khác phải đợi | Hai người cùng bán cái cuối cùng (mục 5.3) |
| 4 | Món nào ngừng kinh doanh thì từ chối. Món nào thiếu thì gom hết vào một danh sách | Gom hết để báo một lần. Báo từng món thì người bán sửa xong món này lại bị báo món kia |
| 5 | Có món thiếu thì dừng, hiện bảng Cần / Còn. Người bán bấm **Vẫn bán** thì mới cho qua | Xem giải thích bên dưới |
| 6–7 | Tạo đơn, chép tên, đơn vị, giá niêm yết, giá bán thật, giá nhập vào từng dòng | Sau này đổi giá, đổi tên thì đơn cũ không đổi theo |
| 8 | Trừ giảm giá. Giảm nhiều hơn tiền hàng thì từ chối | Tổng tiền thành số âm |
| 9 | Ghi số khách trả, tự suy ra trả đủ / đặt cọc / nợ. Trả nhiều hơn tổng thì từ chối | Khách đưa 2 triệu cho đơn 1,56 triệu thì ghi 1.560.000 và thối lại tiền, không ghi 2 triệu |
| 10 | Lưu đơn, tạo mã `HD261226-00001` | Mã có ngày để đọc là biết đơn hôm nào |
| 11 | Trừ kho và ghi sổ kho cho từng món | Bước 3.5 |

Tất cả các bước này là **một khối**: một bước hỏng thì coi như chưa làm bước nào. Ví dụ đang trừ kho món thứ ba thì mất điện, lúc bật lại không có chuyện "có đơn mà kho mới trừ hai món" (mục 5.4).

**Vì sao lại cho "Vẫn bán" khi máy báo hết?** Vì có lúc hàng nằm ngay trước mặt mà máy bảo hết, thường do nhập hàng về chưa kịp ghi phiếu. Chặn cứng thì mất khách vì cái máy. Cho bán thì tồn xuống số âm, và **số âm chính là dấu hiệu nhắc "sổ đang sai, đi kiểm kê"**. Máy vẫn hỏi lại một lần chứ không im lặng cho qua.

**Vì sao ô "Khách trả" không được để trống?** Trước đây để trống thì máy hiểu là trả đủ. Nhưng người bán hay xoá số cũ để gõ số mới, lỡ tay bấm lưu lúc ô đang trống thì khoản nợ biến mất khỏi sổ. Bây giờ phải gõ số, hoặc bấm một trong hai nút **Trả đủ** / **Nợ hết (0 đ)**.

**Code:** `service/order/OrderService.create`, `service/inventory/StockLedger`, `entity/order/SalesOrder.applyPayment`; giao diện `js/sale.js`. Test: `OrderServiceTest`.

**Thầy cô có thể hỏi:**

- *Máy chủ có tin số tiền giao diện gửi lên không?* Chỉ tin đơn giá từng món (vì được phép bớt giá), giảm giá và số khách trả. Thành tiền, tổng đơn, còn nợ, trạng thái đều do máy chủ tự tính lại. Trong database còn có ràng buộc "tổng = tiền hàng − giảm giá" và "đã trả không lớn hơn tổng" để chặn lần cuối.
- *Nhân viên tự sửa đơn giá xuống 1 đồng thì sao?* Máy cho, vì quán cần bớt giá cho khách quen. Nhưng dòng đơn lưu cả giá niêm yết lẫn giá bán thật nên chủ mở đơn ra là thấy. Nếu quán muốn chặt hơn thì đặt mức bớt tối đa cho nhân viên, hiện chưa làm vì quán chưa có nhân viên.

### 4.8. Đặt cọc, nợ, thu nợ

**Chuyện thật.** Khách quen lấy hàng trước, cuối tháng trả. Có khách đặt cọc rồi giao hàng xong mới trả nốt.

**Làm ở đâu.** Đơn hàng → **Đơn còn nợ** → mở đơn → **Thu tiền**.

**Ba tình trạng** do máy suy ra từ số đã trả và tổng đơn:

| Đã trả | Tình trạng | Trong database |
|---|---|---|
| Bằng tổng đơn | Đã trả đủ | `PAID` |
| Lớn hơn 0, nhỏ hơn tổng | Đặt cọc, còn nợ | `PARTIAL` |
| 0 | Chưa trả | `UNPAID` |

**Trên màn hình gõ số vừa thu, nhưng gửi lên máy chủ là tổng đã trả.** Đơn 1.560.000 đã trả 1.000.000, giờ thu 560.000. Người bán gõ 560.000 cho tự nhiên. Giao diện cộng lại rồi gửi: "tổng đã trả bây giờ là 1.560.000, lúc nãy màn hình tôi thấy là 1.000.000".

**Vì sao gửi tổng chứ không gửi "cộng thêm 560.000"?** Mạng chập chờn, yêu cầu tới máy chủ hai lần. Gửi "cộng thêm" thì khách bị cộng hai lần tiền. Gửi "tổng là 1.560.000" thì nhận hai lần vẫn là 1.560.000.

**Vì sao phải gửi kèm số lúc nãy?** Ví dụ đơn 1.000.000, đã trả 200.000:

1. Bố và Mẹ cùng mở đơn này trên hai máy, cả hai màn hình đều ghi "đã trả 200.000".
2. Khách đưa Bố 300.000. Bố lưu, database thành 500.000.
3. Khách đưa Mẹ thêm 400.000. Máy Mẹ vẫn đang hiện 200.000 nên gửi lên 600.000.
4. Không kiểm tra thì 600.000 đè lên 500.000. Khách đã trả 900.000 mà sổ ghi 600.000, **mất dấu 300.000**.

Có số lúc nãy thì ở bước 3 máy chủ thấy 200.000 khác 500.000, từ chối và bảo Mẹ xem lại số mới.

| Luật | Bỏ luật này đi thì sao |
|---|---|
| Nhân viên chỉ ghi **thêm** tiền, không giảm được | Thu tiền của khách rồi sửa sổ thành chưa thu, bỏ tiền vào túi |
| Chủ giảm được (để sửa lúc gõ nhầm) nhưng phải ghi lý do, lý do nằm luôn trong ghi chú của đơn | Vài tháng sau nhìn lại không ai nhớ vì sao số tiền bị sửa |
| Đơn đã huỷ thì không thu tiền | Thu tiền cho món hàng đã trả lại |
| Tìm đơn thường chỉ cho xem tối đa 366 ngày một lần. Riêng đơn còn nợ thì máy chủ không giới hạn (nút **Đơn còn nợ** lấy 5 năm gần nhất) | Khoản nợ từ hai năm trước biến khỏi danh sách, mà nợ càng cũ càng cần thấy |

**Code:** `OrderService.updatePayment`; giao diện `js/orders.js`. Test: `PaymentRulesTest`.

**Thầy cô có thể hỏi:**

- *Có xem được tổng nợ của một khách không?* Chưa. App không có bảng khách hàng, tên và SĐT chỉ là chữ ghi trên đơn. Lúc phỏng vấn quán không yêu cầu quản lý khách, mà bắt tạo hồ sơ khách rồi mới bán được thì đơn nào cũng mất thêm một bước. Hiện xem được danh sách mọi đơn còn nợ và tổng tiền nợ. Nếu làm tiếp thì đây là thứ nên làm đầu tiên.
- *Doanh thu tính lúc bán hay lúc thu tiền?* Lúc bán. Đơn 1.560.000 mà khách mới trả 1.000.000 thì doanh thu hôm đó vẫn là 1.560.000. Muốn biết còn bao nhiêu chưa thu về thì xem đơn còn nợ.

### 4.9. Huỷ đơn

**Chuyện thật.** Khách trả lại hàng, hoặc người bán ghi nhầm đơn.

**Làm ở đâu.** Đơn hàng → mở đơn → **Huỷ đơn**. Chỉ CHỦ thấy nút này. Máy hỏi hai lần vì huỷ rồi không quay lại được. Ở lần hỏi thứ hai, nếu khách đã trả tiền thì máy nhắc "nhớ HOÀN LẠI TIỀN cho khách" kèm số tiền.

**Máy làm gì:**

1. Khoá đơn lại. Đơn đã huỷ rồi thì từ chối.
2. Cộng lại từng món vào kho, mỗi món ghi một dòng `CANCEL_SALE` trong sổ kho.
3. Đổi trạng thái đơn thành `CANCELLED`, ghi giờ huỷ.
4. Ghi nhật ký: ai huỷ, đơn bao nhiêu tiền, khách đã trả bao nhiêu.

| Luật | Bỏ luật này đi thì sao |
|---|---|
| Khoá đơn trước rồi mới xem trạng thái | Hai máy cùng bấm huỷ một đơn, máy nào cũng thấy "còn hiệu lực", kho được cộng **hai lần** |
| Huỷ cả đơn, không huỷ một món | (đây là chỗ làm đơn giản đi, xem mục 7) |
| Đơn huỷ vẫn nằm trong danh sách, chữ bị gạch ngang | Người ta hỏi "đơn 00002 đâu", không ai trả lời được |
| Món đã ngừng kinh doanh vẫn được cộng lại kho | Hàng khách trả vẫn nằm trong kho thật, sổ phải ghi |

**Doanh thu thì sao?** Mọi báo cáo chỉ tính đơn còn hiệu lực, nên đơn vừa huỷ tự biến khỏi doanh thu, không phải sửa ở đâu cả. Có một điểm cần biết: doanh thu bị trừ ở **ngày bán**, không phải ngày huỷ. Hôm nay huỷ đơn của hôm qua thì doanh thu hôm qua giảm.

**Code:** `OrderService.cancel`; giao diện `js/orders.js` (`handleCancelOrder`). Test: `OrderServiceTest.cancelReturnsStockExactlyOnce`.

**Thầy cô có thể hỏi:**

- *Khách đã trả tiền thì phần mềm hoàn tiền thế nào?* Phần mềm không giữ tiền nên không hoàn được. Chủ tự trả lại khách, phần mềm nhắc và ghi vào nhật ký là khách đã trả bao nhiêu trước khi huỷ.

### 4.10. In hoá đơn

**Chuyện thật.** Quán đang dùng hoá đơn giấy. Sau buổi demo, chủ quán muốn lưu đơn xong là có nút in luôn.

**Làm ở đâu.** Nút **In hóa đơn** ở dải xanh sau khi lưu đơn (trang Bán hàng), hoặc trong chi tiết đơn (trang Đơn hàng).

**Hai trang nối với nhau thế nào?** Trang Bán hàng mở địa chỉ `/invoice.html?id=1`, chỉ đưa sang đúng **một con số** là id đơn. Trang hoá đơn dùng số đó hỏi lại máy chủ để lấy đơn. Không chuyển cả nội dung đơn sang, vì nội dung đi qua địa chỉ thì ai cũng sửa được, và lưu lại địa chỉ hôm sau mở ra vẫn phải đúng.

Trang này lấy tên quán, địa chỉ, SĐT từ cấu hình (`APP_SHOP_…` trong file `.env`). Để trống thì in dòng chấm để viết tay.

- Chọn được khổ A4, A5, giấy cuộn 80 mm và 58 mm, hoặc tự nhập kích thước, vì lúc làm chưa biết quán dùng máy in nào.
- Địa chỉ khách gõ lúc in thì chỉ để in, không lưu.
- Khách còn nợ thì trên hoá đơn có dòng "Khách đã trả … – Còn nợ …".
- Đơn đã huỷ vẫn in được nhưng có chữ "ĐÃ HUỶ" to giữa tờ.

**Vì sao in bằng trình duyệt mà không làm file PDF?** Trình duyệt nào cũng in được, không phải cài thêm gì. Cần PDF thì chọn "Lưu thành PDF" trong hộp in.

**Code:** `invoice.html`, `js/invoice.js`, `controller/ShopController`.

**Thầy cô có thể hỏi:**

- *Đây có phải hoá đơn điện tử không?* Không. Đây là hoá đơn bán hàng nội bộ, giống tờ giấy quán đang dùng. Hoá đơn điện tử phải theo quy định của thuế, quán cần thì lập riêng. Hộ kinh doanh có doanh thu từ 1 tỷ đồng/năm trở xuống hiện chưa bắt buộc phải dùng (Nghị định 141/2026/NĐ-CP).

### 4.11. Nhập hàng

**Chuyện thật.** Nhà phân phối chở hàng tới, kèm giá lần này. Phải ghi lại nhập món gì, bao nhiêu, giá bao nhiêu, của ai.

**Làm ở đâu.** Kho → **Nhập hàng**. Hoặc từ thẻ Hàng sắp hết bấm **Nhập hàng** ở món cần nhập. Cả CHỦ và NHÂN VIÊN làm được, vì lúc hàng tới có thể chỉ có nhân viên đang đứng quán.

**Máy làm gì:**

1. Phiếu này lưu chưa (giống bước 0 của bán hàng)?
2. Khoá các món sẽ nhập.
3. Kiểm tra: nhà phân phối còn hợp tác không, món còn kinh doanh không.
4. Tạo phiếu và các dòng, tính tổng tiền, sinh mã `PN261226-00001`.
5. Cộng tồn, ghi sổ kho từng món.
6. Có tích "Cập nhật giá nhập" thì đổi giá nhập của sản phẩm thành giá lần này.
7. Ghi nhật ký.

**Vì sao có ô "Cập nhật giá nhập" để tích hay không?** Thường thì giá nhập mới nhất là giá đúng nên ô này tích sẵn. Nhưng có lúc nhập được một lô rẻ bất thường, chủ không muốn lấy giá đó làm giá chung thì bỏ tích. Giá lần đó vẫn nằm trong phiếu nhập, không mất.

**Vì sao nhập xong không sửa, không xoá phiếu được?** Phiếu đã cộng vào kho, có thể đã bán một phần. Sửa phiếu thì phải tính lại mọi thứ phía sau. Nhập nhầm số lượng thì sửa bằng Kiểm kê, như viết thêm một dòng đính chính.

**Code:** `service/inventory/InventoryService.createReceipt`; giao diện `js/inventory.js`. Test: `InventoryServiceTest`.

**Thầy cô có thể hỏi:**

- *Nhập hai lần với hai giá khác nhau thì tính lãi theo giá nào?* Theo giá nhập đang ghi ở sản phẩm **lúc bán**, tức là giá của lần nhập gần nhất. Ở phần 3, kho có 10 ấm mua 272.000 và 5 ấm mua 280.000, bán 2 cái thì tính cả hai theo 280.000. Kế toán có cách chính xác hơn, ví dụ tính bình quân: (10 × 272.000 + 5 × 280.000) ÷ 15 ≈ 274.667. Em chọn cách đơn giản vì lãi gộp ở đây chỉ để chủ quán tham khảo, không dùng để khai thuế, mà cách bình quân thì mỗi lần nhập, huỷ hay kiểm kê đều phải tính lại giá, dễ sai và khó giải thích cho chủ quán.

### 4.12. Kiểm kê và sổ kho

**Chuyện thật.** Hàng vỡ, mất, quên ghi phiếu. Lâu lâu phải đếm lại.

**Làm ở đâu.** Kho → **Kiểm kê & sổ kho**. Chỉ CHỦ, vì đây là việc sửa thẳng con số tồn.

**Máy làm gì:** lấy số đếm được trừ số trong máy ra chênh lệch, ghi chênh lệch đó thành một dòng `ADJUSTMENT` trong sổ kho, rồi tồn mới bằng số đếm được.

| Luật | Bỏ luật này đi thì sao |
|---|---|
| Nhập số đếm được, không nhập số chênh | Phải tự trừ và nhớ dấu âm, dễ nhầm |
| Gửi kèm số tồn đang hiện trên màn hình. Trong lúc đếm có người vừa bán thì máy từ chối, bảo đếm lại | Máy ghi 13, Mẹ đếm được 13. Đúng lúc đó Tí bán 1 cái, máy còn 12. Mẹ bấm lưu 13, kho **thừa ra một cái không có thật** |
| Đếm được bằng số trong máy thì không ghi gì | Sổ kho đầy những dòng "+0" |

**Sổ kho** là danh sách mọi lần tồn của một món thay đổi. Có năm loại:

| Trong database | Trên màn hình | Khi nào |
|---|---|---|
| `OPENING` | Tồn đầu | Tạo sản phẩm có nhập tồn |
| `RECEIPT` | Nhập hàng | Lưu phiếu nhập |
| `SALE` | Bán hàng | Lưu đơn |
| `CANCEL_SALE` | Huỷ đơn (hoàn kho) | Huỷ đơn |
| `ADJUSTMENT` | Kiểm kê | Đếm thấy lệch |

Trong toàn bộ code backend chỉ có **một hàm** được đổi số tồn: `StockLedger.record`. Hàm đó làm hai việc dính liền nhau: đổi tồn và ghi một dòng sổ. Muốn đổi tồn thì phải đi qua nó, nên không thể có chuyện tồn đổi mà sổ không ghi.

**Thầy cô có thể hỏi:**

- *Đã có sổ kho rồi thì cột tồn trong `product` có thừa không? Cộng sổ kho lại là ra mà.* Cộng thì ra thật, nhưng mỗi lần mở trang Bán hàng phải cộng hàng nghìn dòng cho vài trăm món, càng dùng lâu càng chậm. Giữ thêm cột tồn để xem cho nhanh, và viết để hai chỗ không lệch nhau. Có test `stockAlwaysMatchesLedgerAfterManyOperations` làm nhiều việc liên tiếp rồi so hai con số.

### 4.13. Báo cáo

**Chuyện thật.** Chủ quán muốn biết hôm nay, tuần này, tháng này bán được bao nhiêu; món nào chạy; món nào nằm mãi không ai mua.

**Làm ở đâu.** Trang Báo cáo, chỉ CHỦ.

| Thẻ | Trả lời câu hỏi | Tính thế nào |
|---|---|---|
| Doanh thu | Bán được bao nhiêu tiền? | Cộng tổng tiền các đơn còn hiệu lực theo ngày bán, đã trừ giảm giá. Tuần bắt đầu từ thứ Hai |
| Bán chạy | Món nào nên nhập thêm? | Cộng số lượng (hoặc tiền) của từng món trong các đơn, xếp từ cao xuống |
| Bán chậm | Món nào đang nằm kho? | Món còn tồn mà 30 ngày chưa bán cái nào, hoặc chưa bán lần nào. "Vốn đọng" = tồn × giá nhập. Đổi được số ngày |
| Lợi nhuận gộp | Lãi bao nhiêu trước khi trừ tiền điện, tiền thuê? | Doanh thu − giá nhập của hàng đã bán, dùng giá nhập **đã chép vào đơn lúc bán** |
| Nhật ký | Ai đã làm gì? | Mục 4.15 |

Những điều hay bị hỏi:

- **Đơn còn nợ có tính vào doanh thu không?** Có, tính đủ tổng đơn. Hàng đã giao thì là đã bán.
- **Đơn huỷ?** Không tính ở bất kỳ báo cáo nào.
- **Vì sao bán chạy xếp được theo số lượng và theo doanh thu?** Bóng đèn bán 200 cái mà được ít tiền, bếp từ bán 3 cái mà được nhiều tiền. Hai câu hỏi khác nhau nên có hai cách xếp.
- **Vì sao cộng cột doanh thu ở Bán chạy lại lớn hơn báo cáo Doanh thu?** Bán chạy cộng tiền từng món, chưa trừ phần giảm giá chung của cả đơn. Ở phần 3: 980.000 + 600.000 = 1.580.000, còn doanh thu là 1.560.000, chênh đúng 20.000 tiền giảm giá. Không chia 20.000 đó về từng món được, vì người bán giảm cho cả đơn chứ không giảm cho món nào.
- **Lãi gộp có phải lãi thật không?** Không. Chưa trừ tiền thuê, điện, xăng xe, công người.

**Code:** `service/report/ReportService`, các câu SQL cộng dồn ở `repository/order/SalesOrderRepository`; giao diện `js/reports.js`. Test: `ReportServiceTest`.

### 4.14. Sổ doanh thu Excel mẫu S1a-HKD

**Chuyện thật.** Hộ kinh doanh phải có sổ doanh thu. Quán cần file Excel, không cần PDF.

**Làm ở đâu.** Báo cáo → Doanh thu → **Tải sổ doanh thu (Excel)**.

- **Vì sao là mẫu S1a?** Đây là mẫu cho hộ không phải nộp thuế GTGT và TNCN, tức là doanh thu từ 1 tỷ đồng/năm trở xuống (Thông tư 152/2025, Nghị định 141/2026). Quán nói "theo mẫu hộ dưới 1 tỷ" nên khớp. Vượt 1 tỷ thì phải đổi sang mẫu S2a-HKD.
- Mỗi **ngày** một dòng: "Bán hàng hóa ngày 26/12/2026 (1 đơn)", số tiền. Mẫu cho phép ghi theo từng đơn hoặc theo kỳ, em chọn theo ngày cho gọn.
- Ngày không bán được gì thì không có dòng.
- Số trong file lấy từ **đúng cái hàm** đang tính báo cáo Doanh thu trên màn hình. Viết hai hàm riêng thì sớm muộn cũng có lúc màn hình một số, file một số.
- Tên quán, địa chỉ, mã số thuế lấy từ cấu hình. Để trống thì ra dòng chấm để viết tay.

**Code:** `service/report/ExcelExportService`. Test: `ExcelExportServiceTest`.

### 4.15. Hai loại nhật ký

Tên giống nhau nhưng dùng cho hai việc khác hẳn:

| | Nhật ký thao tác (`activity_log`) | Nhật ký lỗi (`error_log`) |
|---|---|---|
| Ghi cái gì | **Người** làm gì: thu tiền, sửa giảm tiền, huỷ đơn, đổi giá, nhập hàng, kiểm kê, ngừng kinh doanh, tạo và khoá tài khoản… | **App** bị lỗi gì bất ngờ |
| Để làm gì | Thiếu tiền, lệch kho thì biết hỏi ai | Người dùng đọc mã `E-7K3M9Q` qua điện thoại, người làm app tra ra đúng lỗi đó |
| Ai xem | CHỦ xem hết. ADMIN chỉ xem phần tài khoản | ADMIN |
| Ở đâu | Báo cáo → Nhật ký; và "Lịch sử thao tác" trong chi tiết đơn | Quản lý tài khoản → Nhật ký lỗi hệ thống |

**Vì sao bán hàng không ghi vào nhật ký thao tác?** Vì bản thân đơn hàng đã có người bán và giờ bán. Ghi thêm thì nhật ký toàn dòng "bán hàng", muốn tìm một lần sửa tiền phải lướt mãi.

**Vì sao tên người làm được chép vào nhật ký?** Cùng lý do với việc chép giá vào đơn. Sau này đổi tên tài khoản thì dòng cũ vẫn ghi đúng tên lúc đó.

**Nhật ký thao tác không có nút sửa hay xoá**, và máy chủ cũng không có địa chỉ nào để làm việc đó. Nhật ký mà sửa được thì không còn tin được.

**Code:** `service/activity/ActivityLogService`, `service/errorlog/ErrorLogService`, `middleware/GlobalExceptionHandler`; giao diện `js/activity.js`, `js/admin-errors.js`.

### 4.16. Ô nhập tiền và số tiền bằng chữ

**Chuyện thật.** `1500000` và `15000000` nhìn lướt qua giống nhau. Gõ thừa một số 0 là sai chục triệu.

**App làm gì.** Hai việc, ở mọi ô tiền:

- Gõ `320000` thì ô tự thành `320.000`.
- Ngay dưới ô có dòng chữ nhỏ: **Ba trăm hai mươi nghìn đồng**. Gõ thừa số 0 thì thành "Ba triệu hai trăm nghìn đồng", đọc là thấy sai ngay.

Trên hoá đơn cũng có dòng "Bằng chữ", giống tờ hoá đơn giấy của quán.

Cách đọc theo thói quen người Việt: 105 là "một trăm **linh** năm", 21 là "hai mươi **mốt**", 15 là "mười **lăm**", 1.050.000 là "một triệu **không trăm** năm mươi nghìn".

**Chữ này có lưu vào database không?** Không. Database chỉ lưu con số `320000`. Chữ là do trình duyệt đọc con số ra, lúc nào cần thì đọc lại. Lưu cả hai thì có ngày số một đằng chữ một nẻo.

**Dấu chấm có gửi lên máy chủ không?** Cũng không. Trước khi gửi, app bỏ dấu chấm đi, gửi lên là số `320000`.

**Gõ sai thì sao?** Ở ô tiền, gõ chữ hay dấu trừ thì app không nhận ký tự đó, chỉ giữ chữ số. Ở ô số lượng, gõ chữ hoặc gõ ba số lẻ (0,125) thì ô viền đỏ, có câu giải thích ngay bên dưới và không lưu được.

Có luật này là do bản đầu tiên từng sai: gõ `1.5` ở ô đơn giá thì app âm thầm hiểu là 15 đồng, gõ chữ ở ô khách trả thì hiểu là 0 đồng, tức là khách nợ hết. Từ đó rút ra hai điều: **không hiểu thì báo, không đoán**; và **máy hiểu thành số nào thì đọc số đó ra chữ** cho người dùng thấy.

**Vì sao tiền không có số lẻ mà số lượng lại có?** Tiền Việt không có hào, xu, nên tiền là số nguyên. Số lượng thì có mét, mét vuông, nên cho hai chữ số sau dấu phẩy. Nhân ra số lẻ thì làm tròn tới đồng: 3,33 m² × 185.000 = 616.050; 0,33 m × 12.345 = 4.073,85 thành 4.074.

**Code:** `js/ui.js` (`formatMoneyInput`, `moneyToWords`, `checkMoney`, `checkQty`); phía máy chủ `shared/util/Money`, `shared/constant/Limits`.

---

## 5. Các câu "tại sao" gặp ở khắp nơi

Phần 4 đi theo từng việc. Phần này gom những cách làm lặp lại ở nhiều việc, để hiểu một lần rồi gặp ở đâu cũng nhận ra.

### 5.1. Vì sao không có nút xoá hẳn

Nhóm hàng, nhà phân phối, sản phẩm, tài khoản, đơn hàng: chỉ có ẩn, ngừng, khoá, huỷ. Không có thứ nào bị xoá khỏi database.

Lấy ví dụ xoá sản phẩm "Ấm siêu tốc" sau khi đã bán cho anh Tuấn. Đơn của anh Tuấn có một dòng ghi "món số 1". Món số 1 biến mất thì:

- mở lại đơn không biết là món gì;
- báo cáo lãi tháng trước thiếu một khoản;
- sổ kho có mấy dòng không biết của món nào.

Ẩn thì khác: cột `active` thành 0, trang Bán hàng không hiện nữa, nhưng dòng vẫn còn đó cho đơn cũ dùng. Bấm nhầm thì khôi phục được.

Thứ duy nhất xoá thật là ảnh sản phẩm, vì không có gì phụ thuộc vào nó.

### 5.2. Vì sao đơn hàng chép lại tên và giá

Tờ hoá đơn giấy đã đưa khách thì không tự đổi chữ. Đơn trong máy cũng phải như vậy.

Mỗi dòng đơn chép tên hàng, đơn vị tính, giá niêm yết, giá bán thật, giá nhập **đúng lúc bán**. Ngày mai chủ đổi tên, đổi giá, đơn cũ không nhúc nhích. Nếu chỉ ghi "món số 1" rồi lúc xem mới tra giá thì tăng giá hôm nay là doanh thu tháng trước tăng theo.

Cùng một ý đó, nhật ký chép lại tên người làm.

### 5.3. Hai người cùng bán cái cuối cùng

Còn đúng 1 cái ấm. Mẹ bán ở quầy, Tí bán trên điện thoại, bấm lưu gần như cùng lúc:

| Lúc | Đơn của Mẹ | Đơn của Tí | Tồn |
|---:|---|---|---:|
| 1 | Máy chủ **khoá** dòng "ấm", đọc thấy còn 1 | | 1 |
| 2 | | Máy chủ muốn đọc dòng "ấm" nhưng đang bị khoá, **đứng đợi** | 1 |
| 3 | Đủ hàng. Trừ còn 0, lưu xong thì mở khoá | | 0 |
| 4 | | Hết đợi, đọc được số mới: còn 0. Báo "Cần 1, Còn 0" | 0 |

Không có khoá thì ở lúc 2, Tí cũng đọc được "còn 1". Cả hai đều thấy đủ hàng, cả hai đều bán, trong khi ngoài kho chỉ có một cái.

Đợi ở đây chỉ vài phần nghìn giây, người dùng không cảm thấy.

Trong code, chỗ khoá là `lockProductsForUpdate`, ra câu SQL `SELECT … FOR UPDATE`. Bán hàng, nhập hàng, kiểm kê, huỷ đơn đều gọi hàm này trước khi đụng tới tồn.

**Muốn thấy tận mắt thì chạy `java tools\ThuDongThoi.java`** (hướng dẫn ở `tools/README.md`): 10 máy cùng bán một món chỉ còn 1 cái, kết quả 1 máy bán được, 9 máy được báo thiếu hàng. Thử bỏ dòng khoá trong code rồi chạy lại thì 2 máy cùng bán được cái đó, mà tồn vẫn ghi là 0.

**Vì sao luôn khoá theo thứ tự id từ nhỏ tới lớn?** Đơn A cần món 1 và 2, đơn B cần món 2 và 1. Đơn A khoá món 1 rồi đợi món 2, đơn B khoá món 2 rồi đợi món 1. Hai bên đợi nhau mãi. Cả hai cùng khoá món 1 trước thì chỉ có một bên phải đợi.

### 5.4. Tất cả hoặc không gì cả

Lưu một đơn hai món phải ghi vào bốn bảng: `sales_order` một dòng, `sales_order_item` hai dòng, `stock_movement` hai dòng, `product` sửa hai dòng. Đang ghi giữa chừng mà mất điện thì có thể ra cảnh: đơn đã lưu, món thứ nhất đã trừ kho, món thứ hai chưa trừ.

Vì vậy bảy lần ghi đó được gói thành một khối (transaction). MySQL chỉ chốt khi cả khối xong. Hỏng ở bất kỳ chỗ nào thì mọi thứ quay về như trước khi bấm nút.

Trong code, đó là chữ `@Transactional` đặt trên đầu hàm `create`, `cancel`, `updatePayment`, `createReceipt`, `adjust`…

### 5.5. Giao diện kiểm tra rồi, sao máy chủ còn kiểm tra nữa

Hai chỗ kiểm tra để làm hai việc khác nhau:

- **Giao diện** kiểm tra để báo **nhanh**: gõ sai là thấy viền đỏ ngay, không phải đợi mạng.
- **Máy chủ** kiểm tra để **chặn thật**. Người biết kỹ thuật có thể gửi thẳng yêu cầu tới máy chủ mà không cần mở trang web, khi đó mọi kiểm tra ở giao diện coi như không có. Ngoài ra số liệu trên màn hình có thể đã cũ.

Bên dưới còn lớp thứ ba là **database**, với các ràng buộc `CHECK`: số lượng phải lớn hơn 0, đã trả không vượt tổng đơn, trạng thái thanh toán phải khớp với số tiền… Lớp này phòng khi chính code máy chủ viết sai.

Ví dụ "khách trả nhiều hơn tổng đơn" bị chặn cả ba nơi: `sale.js` hiện câu đỏ dưới ô, `OrderService` trả lỗi `INVALID_PAYMENT`, và bảng `sales_order` có ràng buộc `ck_sales_order_paid`.

### 5.6. Vì sao phải gửi kèm số cũ trên màn hình

Khoá ở mục 5.3 chỉ bắt hai người đi **lần lượt**, không biết người đi sau đang nhìn vào số đã cũ. Mở trang lúc 9:00, tới 9:10 mới bấm lưu, trong mười phút đó người khác có thể đã đổi rồi.

Cách làm: lúc lưu, giao diện gửi kèm "lúc nãy tôi thấy số này". Máy chủ so với số thật, khác thì từ chối và bảo xem lại.

| Việc | Số gửi kèm | Không có thì hỏng thế nào |
|---|---|---|
| Thu nợ | Số khách đã trả | Mất dấu một lần thu tiền (ví dụ Bố và Mẹ ở mục 4.8) |
| Kiểm kê | Tồn trên hệ thống | Kho thừa ra một cái không có thật (mục 4.12) |
| Sửa sản phẩm | Giá bán, giá nhập | Giá nhập mới bị giá cũ đè lên (mục 4.4) |

### 5.7. Vì sao mỗi giỏ hàng có một mã riêng

Bấm Lưu mà mạng rớt thì có hai khả năng: yêu cầu chưa tới máy chủ, hoặc máy chủ đã lưu xong nhưng câu trả lời không về được. Đứng ở phía người bán thì **không phân biệt được**. Bấm lại thì sợ trùng, không bấm thì sợ mất đơn.

App giải quyết bằng cách cho mỗi giỏ một mã ngẫu nhiên, ví dụ `3f2a9c1e-7b1d-4c55-…`. Bấm lưu bao nhiêu lần cũng gửi đúng mã đó, nên người bán cứ yên tâm bấm lại. Máy chủ thấy mã đã có thì trả đơn cũ. Lưu xong, bắt đầu giỏ mới thì mới đổi mã.

Có một trường hợp lắt léo: lần đầu máy chủ đã lưu, người bán không biết, lại **sửa giỏ** rồi mới bấm lưu lại. Mã cũ mà nội dung khác. Máy không đoán, nó hỏi: đây là đơn khác hay chỉ muốn xem lại đơn cũ?

Phiếu nhập hàng cũng có mã như vậy.

### 5.8. Vì sao không lưu những thứ tính ra được

Tình trạng "sắp hết", số tiền còn nợ, doanh thu, số tiền bằng chữ đều **không** có cột trong database. Lúc cần thì tính ra từ những con số gốc.

Cứ lưu thêm một bản là có thêm một chỗ phải nhớ sửa. Quên một lần là hai nơi nói hai số khác nhau, và không biết tin bên nào.

Có vài ngoại lệ, đều có lý do và đều có cách giữ cho khớp:

| Vẫn lưu dù tính ra được | Vì sao | Giữ cho khớp bằng cách |
|---|---|---|
| Tồn kho của sản phẩm | Xem liên tục, cộng cả sổ kho mỗi lần thì chậm | Chỉ một hàm `StockLedger.record` được đổi, đổi là ghi sổ luôn |
| Tổng tiền, tình trạng thanh toán của đơn | Để lọc "đơn còn nợ" cho nhanh | Ràng buộc `CHECK` trong database: sai công thức là không cho ghi |

### 5.9. Vì sao phải chốt giờ Việt Nam

Quán mở cửa 6 giờ 30. Máy chủ thuê trên mạng thường để giờ quốc tế, chậm hơn Việt Nam 7 tiếng. Đơn bán lúc 6:45 sáng ngày 26 sẽ bị ghi là 23:45 ngày 25, và rơi vào doanh thu **hôm qua**.

Nên lúc khởi động, app tự đặt giờ của mình là giờ Việt Nam, máy chủ để giờ gì cũng kệ (file `BackendApplication.java`).

### 5.10. Vì sao câu báo lỗi vừa có chữ vừa có mã

Mỗi lỗi máy chủ trả về có hai phần. **Chữ** để người dùng đọc: "Khách đã trả 500.000 đ. Có thể máy khác vừa thu…". **Mã** để giao diện biết phải làm gì tiếp: thấy `INSUFFICIENT_STOCK` thì mở bảng Cần / Còn kèm nút Vẫn bán, thấy `CONCURRENT_UPDATE` thì tải lại số mới. Câu chữ sửa lúc nào cũng được, mã thì giữ nguyên.

Lỗi bất ngờ, tức là lỗi do code sai chứ không phải người dùng làm sai, thì chỉ hiện "có lỗi, mã `E-7K3M9Q`". Chi tiết kỹ thuật nằm trong nhật ký lỗi cho ADMIN xem. Hiện cả ra màn hình thì người dùng không hiểu, còn kẻ xấu lại biết được tên bảng, câu SQL bên trong.

### 5.11. Vì sao cả hệ thống chỉ là một chương trình

Có cách làm chia ra nhiều chương trình nhỏ: một cái lo đơn hàng, một cái lo kho, gọi nhau qua mạng. Quán này chỉ có một máy chủ và vài người dùng, chia ra không nhanh hơn. Mà lưu đơn và trừ kho khi đó nằm ở hai chương trình khác nhau, muốn "tất cả hoặc không gì cả" (mục 5.4) thì khó hơn nhiều.

Bên trong một chương trình, code vẫn chia theo từng phần: danh mục, kho, đơn hàng, báo cáo, tài khoản. Phần kho không tự ý sửa bảng sản phẩm mà phải gọi qua phần danh mục. Nhờ vậy tìm chỗ sửa vẫn dễ.

---

## 6. Muốn đổi một thứ thì sửa ở đâu

| Muốn đổi | Sửa ở đâu | Nhớ |
|---|---|---|
| Tên quán, địa chỉ, SĐT trên hoá đơn và Excel | `backend/.env`, các dòng `APP_SHOP_…`, rồi chạy lại | Chữ có dấu phải viết kiểu `C\u1eeda h\u00e0ng`, xem hướng dẫn ở đầu file `.env.example` |
| Số lần gõ sai trước khi khoá, thời gian khoá | `application.properties`: `app.login.*`, `app.pin.*` | |
| Số ngày mặc định của báo cáo Bán chậm | `application.properties`: `app.report.slow-moving-days` | Trên trang vẫn đổi tạm được |
| Cho nhân viên làm thêm một việc, ví dụ kiểm kê | **Ba chỗ**: `SecurityConfig.java` (cho phép thật); bỏ chữ `owner-only-action` ở thẻ đó trong `inventory.html` (hiện nút); các dòng xét `isOwner` trong `js/inventory.js` | Thiếu chỗ đầu thì thấy nút mà bấm bị từ chối. Thiếu hai chỗ sau thì được phép mà không thấy nút, hoặc bấm không ăn thua |
| Thêm một cột cho sản phẩm, ví dụ "bảo hành (tháng)" | 1. File mới `db/migration/V0009__….sql` thêm cột. 2. `entity/catalog/Product`. 3. `dto/catalog/request/ProductRequest` và `response/ProductResponse`. 4. `CatalogService` (lúc tạo và lúc sửa). 5. `products.html`, `js/products.js` | **Không sửa** file `V0001`–`V0008` đã chạy. App so lại dấu vết các file đó lúc khởi động, thấy khác là không chạy nữa |
| Thêm hình thức thanh toán, ví dụ quẹt thẻ | 1. `entity/order/PaymentMethod`. 2. File migration mới, sửa ràng buộc `ck_sales_order_payment_method`. 3. Nút chọn trong `index.html`. 4. Chữ hiển thị trong `js/ui.js` | Quên bước 2 thì chọn quẹt thẻ là lỗi, vì database chỉ nhận `CASH` và `TRANSFER` |
| Câu báo lỗi | Tìm đúng câu đó trong code (đa số nằm ở `service/…` và `shared/constant/ErrorMessage`) | Giữ nguyên mã lỗi, giao diện đang dùng mã để xử lý |
| Mẫu file Excel | `service/report/ExcelExportService` | Chạy lại `ExcelExportServiceTest` |
| Khổ giấy in hoá đơn | `js/invoice.js`, bảng `PAPERS` | |
| Thời gian tự che giá nhập | `js/products.js`, hằng `COST_AUTO_HIDE_MS` | |
| Luật bán hàng | `service/order/OrderService` | Sửa xong chạy `.\mvnw.cmd test`. Có test đỏ nghĩa là đã đụng vào một luật cũ, xem lại có đúng ý mình không |

Sửa giao diện (`.html`, `.js`, `.css`) thì chỉ cần tải lại trang. Sửa Java, `application.properties` hoặc `.env` thì phải chạy lại backend.

---

## 7. Những chỗ làm đơn giản đi và hạn chế đã biết

Nói được phần này là một điểm cộng, vì nó cho thấy mình biết app dừng ở đâu và vì sao.

| Hiện tại | Gặp lúc nào thì thấy thiếu | Vì sao chấp nhận | Nếu làm tiếp |
|---|---|---|---|
| Huỷ cả đơn, không trả lại từng món | Khách mua 5, trả 1: phải huỷ đơn cũ rồi lập đơn mới 4 cái | Quán chưa yêu cầu. Làm trả từng món thì phải sửa theo cả phần nợ, doanh thu và hoá đơn | Thêm phiếu trả hàng |
| Lãi tính theo giá nhập gần nhất | Giá nhập lên xuống nhiều thì lãi hơi lệch (mục 4.11) | Chỉ để tham khảo | Tính giá nhập bình quân |
| Không có danh sách khách hàng | Muốn xem một khách đang nợ tổng bao nhiêu | Quán chưa yêu cầu, và tạo hồ sơ khách thì đơn nào cũng thêm một bước | Thêm bảng khách hàng, gợi ý theo SĐT |
| Mỗi đơn một hình thức thanh toán; thu nợ không hỏi hình thức | Khách trả nửa tiền mặt nửa chuyển khoản | Chưa hỏi được quán có cần không. Hiện ghi thêm vào ô ghi chú của đơn | Thêm bảng ghi từng lần trả tiền |
| Huỷ đơn thì doanh thu bị trừ ở ngày bán | Đã nộp file Excel tháng trước rồi mới huỷ một đơn của tháng trước | Đổi lại, báo cáo lúc nào cũng khớp với các đơn còn hiệu lực. Huỷ xong thì nhớ tải lại file | Khoá không cho huỷ đơn của kỳ đã kê khai |
| Trang đang mở không tự cập nhật | Hai máy cùng bán, máy này không thấy ngay tồn mới | Lúc lưu máy chủ luôn kiểm tra lại nên không sai số | Cho máy chủ báo sang trình duyệt khi có thay đổi |
| Nhân viên vẫn lấy được giá nhập nếu biết gọi thẳng máy chủ | Nhân viên rành kỹ thuật | Nhân viên là người lập phiếu nhập, tự tay gõ giá nhập, nên có giấu cũng không giấu hết được | Chỉ gửi giá nhập cho CHỦ, phiếu nhập của nhân viên bỏ cột giá |
| Ô lọc Người bán chỉ có người đang làm | Muốn lọc riêng đơn của nhân viên đã nghỉ | Chọn "Tất cả người bán" vẫn thấy đơn và tên người đó | Thêm người đã nghỉ vào ô lọc |
| Khởi động lại máy chủ thì ai cũng phải đăng nhập lại | Lúc cập nhật app | Chọn lúc quán đóng cửa mà cập nhật | Lưu phiên đăng nhập ra ngoài bộ nhớ |
| Mất mạng thì không lưu được đơn | Rớt mạng ở quán | Giỏ vẫn còn trên máy, có mạng lại bấm lưu tiếp | Cho bán lúc mất mạng rồi đồng bộ sau, việc này lớn |
| Hoá đơn in ra không phải hoá đơn điện tử | Khách cần xuất hoá đơn đỏ | Ngoài phạm vi đồ án | Nối với nhà cung cấp hoá đơn điện tử |

---

## 8. Tự kiểm tra

Đọc câu hỏi, tự nói ra câu trả lời thành tiếng. Nói được trơn tru thì qua, ấp úng thì đọc lại mục ghi bên cạnh.

1. Kể lại từ đầu tới cuối: bấm "Lưu & trừ kho" thì những bảng nào đổi, đổi thế nào? *(3.5)*
2. Vì sao chỉ thêm một sản phẩm mà bảng `stock_movement` cũng có thêm dòng? *(3.3)*
3. Mẹ sửa giá bán, đơn hôm qua có đổi không? Vì sao? *(3.10, 5.2)*
4. Còn 1 cái, hai người cùng bấm bán. Kể từng bước chuyện gì xảy ra. *(5.3)*
5. Đang lưu đơn thì mất điện, có khi nào có đơn mà chưa trừ kho không? *(5.4)*
6. Mạng rớt, người bán bấm lưu hai lần. Vì sao không ra hai đơn? *(3.6, 5.7)*
7. Bố và Mẹ cùng thu nợ một đơn trên hai máy thì sao? *(4.8)*
8. Máy báo hết hàng mà hàng nằm ngay trước mặt thì làm thế nào? Vì sao lại cho tồn âm? *(4.7)*
9. Nhân viên có xem được doanh thu không? Nếu họ gõ thẳng địa chỉ trang báo cáo thì sao? *(2.3, 3.13)*
10. Vì sao ẩn nhóm hàng thì bị chặn, còn ngừng nhà phân phối thì được? *(4.3)*
11. Đơn khách mới đặt cọc 1 triệu trên tổng 1,56 triệu thì doanh thu hôm đó là bao nhiêu? *(3.7, 4.13)*
12. Huỷ đơn thì sổ kho có mất dòng "bán" không? *(3.8)*
13. Số tiền bằng chữ có lưu trong database không? *(4.16)*
14. Vì sao có cả cột tồn lẫn sổ kho, không thừa à? *(4.12)*
15. Trang Bán hàng biết sản phẩm mới do trang Sản phẩm vừa thêm bằng cách nào? *(2.2)*
16. PIN chỉ có 4 số, có an toàn không? *(4.2)*
17. Tổng cột doanh thu ở Bán chạy lớn hơn báo cáo Doanh thu, có phải lỗi không? *(4.13)*
18. App của em còn hạn chế gì? Kể ba cái và nói vì sao chấp nhận. *(7)*
