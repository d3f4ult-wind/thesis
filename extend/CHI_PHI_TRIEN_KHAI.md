# Chi phí đặt hệ thống ở quán hay thuê máy chủ

File này trả lời góp ý số 5 của khách: "hết bao nhiêu tiền thì mới quyết được đặt ở đâu". Bảng giá trong báo cáo (chương 4) lấy từ đây.

Giá tra lại ngày **28/12/2026**, đơn vị là đồng. Giá trên mạng đổi liên tục nên trước khi chốt với khách thì mở lại các link ở mục 4.

## 1. Kết quả

| Cách đặt | 1 năm | 3 năm |
|---|---:|---:|
| Ở quán, chỉ dùng trong nhà | 3.024.000 | 5.693.000 |
| Ở quán, thêm dùng từ xa, tên miền `.biz.vn` | 3.024.000 | 5.693.000 |
| Ở quán, thêm dùng từ xa, tên miền `.com` | 3.474.000 | 7.043.000 |
| Máy chủ miễn phí Oracle Cloud | 0 | 0 |
| Thuê Vietnix, gói rẻ | 2.508.000 | 7.524.000 |
| Thuê CloudFly | 5.280.000 | 15.840.000 |
| Thuê Viettel IDC | 7.368.000 | 22.104.000 |
| Thuê DigitalOcean (Singapore) | 7.560.000 | 22.680.000 |

Nói gọn cho khách:

- **Quán có sẵn máy tính và để bật cả ngày** thì đặt ở quán rẻ nhất về lâu dài. Tốn điện và một bộ lưu điện mua một lần.
- **Muốn đi giao hàng vẫn mở được, không phụ thuộc máy ở quầy** thì thuê máy chủ. Gói Vietnix rẻ hơn đặt ở quán trong năm đầu, sang năm thứ hai thì bắt đầu đắt hơn.
- **Oracle miễn phí** nghe thích nhất nhưng phải có thẻ để xác minh, có lúc hết máy để tạo, máy ít dùng có thể bị thu lại. Dùng để thử thì được, để tiền bạc của quán nằm ở đó thì phải sao lưu đều. Từ giữa năm 2026 Oracle giảm gói này còn 2 nhân, 12 GB bộ nhớ, vẫn đủ cho app.
- **Hai chỗ miễn phí khác không hợp với quán.** Render: cơ sở dữ liệu miễn phí hết hạn sau 30 ngày. Vercel: gói miễn phí chỉ cho dùng cá nhân, không cho dùng vào việc kinh doanh.

## 2. Các con số tính ra thế nào

**Tiền điện.** Máy tính văn phòng bật cả ngày, tắt màn hình, giả định ăn 50 W:

```
50 W × 24 giờ × 30 ngày        = 36.000 Wh = 36 kWh một tháng
36 kWh × 3.089 đồng            = 111.204 đồng một tháng
111.204 × 12 tháng             = 1.334.448 đồng một năm
```

**Ở quán, năm đầu:** 1.334.448 tiền điện + 1.690.000 bộ lưu điện = **3.024.448**.
**Ở quán, 3 năm:** 1.334.448 × 3 + 1.690.000 = **5.693.344** (bộ lưu điện chỉ mua một lần).

**Tên miền .com:** cộng thêm 450.000 mỗi năm. Tên miền `.biz.vn` thì hộ kinh doanh được miễn phí ba năm, tính từ 1/1/2027.

**Thuê máy chủ:** lấy giá trả từng tháng × 12 và × 36. DigitalOcean 24 đô la × 26.250 đồng = 630.000 đồng một tháng.

## 3. Những gì chưa tính, nói trước để khách khỏi bất ngờ

- **Thuế VAT.** Giá điện, CloudFly chưa gồm VAT. Bộ lưu điện đã gồm.
- **Internet và máy tính, điện thoại để bán hàng.** Cách nào cũng cần, coi như quán đã có. Nếu phải mua máy mới để đặt ở quán thì cộng thêm tiền máy.
- **Công cài đặt, kiểm tra sao lưu.** Cách nào cũng cần một người làm.
- **Giảm giá khi trả trước.** Ví dụ CloudFly giảm 20% nếu trả trước một năm, 30% nếu trả trước ba năm. Bảng trên lấy giá trả từng tháng cho dễ so.
- **HTTPS để dùng từ xa.** Phần mềm (Cloudflare Tunnel hoặc Caddy) miễn phí, nhưng bộ Docker hiện tại **chưa kèm**, phải làm thêm trước khi mở ra Internet.
- **Khoá Gemini để đọc ảnh bảng giá.** Dùng ít thì có mức miễn phí của Google. Không dùng chức năng đó thì khỏi cần.

**Cần máy khoẻ cỡ nào.** Bảng trên lấy gói 2 nhân, 4 GB bộ nhớ. Lúc chạy thử với 20.000 đơn, phần Java chiếm khoảng 370 MB, phần giao diện khoảng 130 MB, còn lại là PostgreSQL, Redis, kho ảnh và Windows hoặc Linux. Máy 4 GB là thoải mái cho lúc chạy. Lúc build thì tốn hơn, mình chưa đo.

Máy miễn phí của Oracle dùng chip ARM, khác máy tính thường. Image kho ảnh `pgsty/silo` đang dùng có sẵn bản ARM, các image còn lại là loại phổ biến nên cũng có, nhưng mình **chưa chạy thử** trên máy ARM.

## 4. Nguồn giá

| Khoản | Giá | Nguồn |
|---|---|---|
| Điện kinh doanh, hạ áp, giờ bình thường | 3.089 đồng/kWh, chưa VAT | Quyết định 2892/QĐ-BCT, áp dụng từ 1/11/2026. Bảng giá: https://pbgdpl.cantho.gov.vn/quy-dinh-ve-gia-ban-dien |
| Bộ lưu điện 1000VA CyberPower | 1.690.000, đã có VAT | https://www.anphatpc.com.vn/ups-cyber-power-1000va-bu1000e.html |
| Tên miền `.biz.vn` | Miễn phí 3 năm, từ 1/1/2027 tới 31/12/2030 | Thông tư 149/2026/TT-BTC. https://doanhnhan.baophapluat.vn/ten-mien-vn-mien-phi-3-nam-mo-rong-co-hoi-hien-dien-so-cho-doanh-nghiep.html |
| Tên miền `.com` | 450.000 một năm | https://sapo.vn/bang-gia-dang-ky-ten-mien.html |
| Vietnix VPS CHEAP 2 (2 nhân, 4 GB) | 209.000 một tháng | Bài so sánh của AZDIGI, bài không ghi ngày: https://azdigi.com/blog/kien-thuc-vps/azdigi-vs-vietnix-detailed-vps-comparison-from-actual-users |
| CloudFly Premium 4 (2 nhân, 4 GB) | 440.000 một tháng, chưa VAT | https://cloudfly.vn/en/cloud-server |
| Viettel IDC gói cơ bản (2 nhân, 4 GB) | 614.000 một tháng | Bài của GreenNode: https://greennode.ai/blog/cloud-server-bang-gia-thue |
| DigitalOcean Basic (2 nhân, 4 GB) | 24 đô la một tháng | https://www.digitalocean.com/pricing/droplets |
| Oracle Always Free giảm còn 2 nhân, 12 GB | 0 | https://linuxiac.com/?p=214114. Trang chính thức: https://docs.oracle.com/en-us/iaas/Content/FreeTier/resourceref.htm |
| Render, Vercel gói miễn phí | 0 | https://render.com/free và https://vercel.com/docs/limits/fair-use-guidelines |
| Tỷ giá | 26.250 đồng một đô la | Vietcombank bán ra ngày 12/12/2026, theo Thời báo Tài chính Việt Nam |

Giá Vietnix và Viettel IDC lấy qua bài viết của bên khác chứ không phải trang của chính họ, nên tin ở mức vừa phải. Muốn chắc thì gọi hỏi báo giá.
