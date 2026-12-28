# Chạy cả hệ thống bằng Docker

File này trả lời ba việc bạn ấy nhắn, rồi hướng dẫn chạy từ đầu, mở cho điện thoại trong nhà, sao lưu và xử lý lỗi hay gặp.

## 1. Chạy lần đầu

Mở Docker Desktop, đợi nó báo "running", rồi mở terminal ở `E:\thesis`:

```
docker compose up -d --build
```

Lần đầu máy phải tải image và thư viện nên lâu, tuỳ mạng. Các lần sau nhanh hơn nhiều. Xong thì xem năm phần đã khoẻ chưa:

```
docker compose ps
```

Cột STATUS của `backend`, `frontend`, `postgres`, `redis` phải ghi `healthy`. Phần `minio` chỉ ghi `Up` là đúng, vì mình không đặt kiểm tra cho nó. Sau đó mở http://localhost:3001.

**Đăng nhập lần đầu:** mở file `backend\.env.production` bằng Notepad, xem hai dòng `APP_ADMIN_PHONE` và `APP_ADMIN_PASSWORD`. Đó là quản trị viên. Quản trị viên không bán hàng được, chỉ tạo tài khoản và cửa hàng. Trình tự là:

1. Vào **Tài khoản**, tạo tài khoản cho bố, mẹ, con.
2. Vào **Cửa hàng**, tạo một cửa hàng, thêm từng người vào với vai trò Chủ hoặc Nhân viên.
3. Đăng xuất, đăng nhập bằng tài khoản Chủ rồi mới thêm hàng và bán.
4. Đổi mật khẩu quản trị ngay sau lần đăng nhập đầu.

## 2. Ba điều bạn ấy nhắn nghĩa là gì

### Điều 1: build toàn bộ để chạy ở localhost:3001, và thêm .env.production vào image

"Build" là đóng gói code thành **image**, một cái hộp có sẵn mọi thứ để chạy. Docker Compose mở năm hộp cùng lúc và nối chúng với nhau.

Dự án có **hai** file cùng tên `.env.production`, và hai file này phải đối xử khác nhau:

| File | Bên trong có gì | Có đưa vào image không |
|---|---|---|
| `frontend/.env.production` | Đúng một dòng: địa chỉ API mà trình duyệt gọi tới | **Có.** Next.js chép địa chỉ này vào code giao diện lúc build, thiếu file là build không được |
| `backend/.env.production` | Mật khẩu database, khoá ký thẻ đăng nhập, khoá Gemini | **Không.** Docker Compose đưa vào lúc chạy (dòng `env_file`) |

Vì sao file của backend không cho vào image: ai có image cũng mở ra đọc được mọi file bên trong. Gửi image cho người khác, hay đẩy lên Docker Hub, là gửi luôn mật khẩu. Đưa vào lúc chạy thì kết quả y hệt mà image sạch.

Mình đã thử lại điều này: mở từng lớp của hai image ra tìm mật khẩu database và khoá ký thẻ, không thấy ở lớp nào.

### Điều 2: mở cổng backend 3000 và frontend 3001

Container giống căn phòng kín, "expose port" là trổ một cái cửa. Giao diện cần cửa 3001 thì ai cũng hiểu. Còn API cần cửa 3000 vì code giao diện chạy **trong trình duyệt của người dùng**, và chính trình duyệt gọi thẳng tới API. Nếu chỉ mở 3001 thì trang vẫn hiện ra nhưng bấm Đăng nhập sẽ báo không kết nối được.

Database, Redis, kho ảnh thì **không** mở ra ngoài. Chỉ backend và frontend nói chuyện với chúng, qua mạng riêng của Docker.

| Phần | Làm gì | Cửa mở ra ngoài |
|---|---|---|
| `frontend` | Giao diện Next.js | 3001 |
| `backend` | API Spring Boot | 3000 |
| `postgres` | Database: hàng hoá, đơn, sổ kho | không |
| `redis` | Thẻ đăng nhập, đếm số lần gõ sai mật khẩu | không |
| `minio` | Kho ảnh sản phẩm | 9001 (trang quản lý ảnh, chỉ mở từ chính máy này) |

### Điều 3: GEMINI_API_KEY

Gemini là AI của Google. Khoá này dùng cho **một** chức năng: chụp ảnh bảng giá hay hoá đơn rồi để AI đọc ra danh sách sản phẩm. Để trống thì chỉ chức năng đó báo lỗi, bán hàng vẫn bình thường.

Khoá đặt ở dòng `GEMINI_API_KEY=` trong `backend\.env.production`. Sửa xong gõ `docker compose up -d` để backend nhận khoá mới.

Hai điều cần nhớ:

- Khoá bạn ấy gửi đã đi qua tin nhắn, nên coi như đã lộ. Vào https://aistudio.google.com/apikey xoá khoá đó, tạo khoá mới rồi tự dán vào file. Đừng gửi khoá qua chat.
- Ảnh đem đọc sẽ được gửi sang máy chủ của Google. Không chụp giấy tờ có thông tin khách.

## 3. Các lệnh hay dùng

```
docker compose ps                    xem phần nào đang chạy, phần nào hỏng
docker compose logs -f backend       xem log máy chủ, bấm Ctrl+C để thoát
docker compose restart backend       khởi động lại một phần
docker compose down                  tắt hết, dữ liệu vẫn còn
docker compose up -d --build         sửa code xong, đóng gói lại rồi chạy
```

Cẩn thận với `docker compose down -v`: chữ `-v` xoá luôn volume, tức là **mất sạch dữ liệu**.

Muốn xem thẳng trong database:

```
docker compose exec postgres psql -U thesis thesis
```

## 4. Mở bằng điện thoại trong nhà

Mặc định chỉ chính máy này mở được app. Muốn điện thoại cùng Wi-Fi mở được thì sửa bốn chỗ. Ví dụ máy tính có địa chỉ `192.168.1.10` (xem bằng lệnh `ipconfig`, dòng IPv4 Address):

1. `frontend\.env.production`: `NEXT_PUBLIC_API_URL=http://192.168.1.10:3000`
2. `backend\.env.production`: `CORS_ALLOWED_ORIGINS=http://192.168.1.10:3001,http://localhost:3001`
3. `backend\.env.production`: `COOKIE_SECURE=false`
4. Tạo file `.env` ở `E:\thesis` với một dòng `BIND_ADDRESS=0.0.0.0`

Rồi build lại (bắt buộc, vì địa chỉ API nằm sẵn trong code giao diện):

```
docker compose up -d --build
```

Vì sao phải đủ bốn chỗ:

- Chỗ 1: "localhost" trên điện thoại nghĩa là chính cái điện thoại, nên phải ghi địa chỉ thật của máy tính.
- Chỗ 2: API chỉ nhận yêu cầu từ trang nằm trong danh sách này, trang lạ bị chặn.
- Chỗ 3: cookie đăng nhập mặc định chỉ gửi qua https. Mạng trong nhà chưa có https nên phải nới ra, không thì tải lại trang là bị đăng xuất.
- Chỗ 4: mặc định Docker chỉ mở cửa cho chính máy này.

Nếu Windows hỏi cho phép qua tường lửa thì chọn mạng riêng (Private). Cách này chỉ dùng trong mạng nhà. Đưa lên Internet thì phải có https, và để `COOKIE_SECURE=true`.

## 5. Sao lưu và khôi phục

Sao lưu database ra một file, cất **ngoài** thư mục dự án vì trong đó có tên và số điện thoại khách:

```
docker compose exec postgres sh -c 'pg_dump -U "$POSTGRES_USER" -Fc -f /tmp/sao-luu.dump "$POSTGRES_DB"'
docker compose cp postgres:/tmp/sao-luu.dump E:\sao-luu\2026-12-27.dump
```

Thư mục `E:\sao-luu` phải tạo trước. Hai lệnh trên gõ trong PowerShell. Không dùng dấu `>` để ghi ra file, vì PowerShell bản cũ đổi mã chữ làm hỏng file.

Khôi phục, **đè lên** dữ liệu đang có:

```
docker compose stop backend
docker compose cp E:\sao-luu\2026-12-27.dump postgres:/tmp/sao-luu.dump
docker compose exec postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists --single-transaction /tmp/sao-luu.dump'
docker compose start backend
```

`--single-transaction` nghĩa là hoặc khôi phục trọn vẹn, hoặc không đổi gì. Ảnh sản phẩm nằm ở kho ảnh, chưa có trong file này. Chép riêng bằng `docker compose cp minio:/data E:\sao-luu\anh`.

## 6. Lỗi hay gặp

| Thấy gì | Vì sao | Làm gì |
|---|---|---|
| `env file ... .env.production not found` | Thiếu file bí mật | Chép `backend\.env.production.example` thành `backend\.env.production` rồi điền |
| `failed to bind host port ... 3000: address already in use` | Chương trình khác đang chiếm cổng. Grafana cũng mặc định cổng 3000 | Tắt chương trình đó rồi `docker compose up -d` |
| Backend cứ `Restarting`, log ghi `password authentication failed for user` | Mật khẩu trong file khác mật khẩu lúc tạo database lần đầu. Database chỉ nhận mật khẩu một lần duy nhất, lúc mới tạo | Chưa có dữ liệu gì thì `docker compose down -v` rồi chạy lại. Có dữ liệu thì trả lại mật khẩu cũ trong file |
| Log ghi `JWT_SECRET phải dài ít nhất 32 ký tự` | Khoá ký thẻ quá ngắn | Điền chuỗi dài hơn |
| Log ghi `APP_ADMIN_PASSWORD chưa dùng được` | Mật khẩu quản trị dễ đoán | Đặt mật khẩu khác, từ 8 ký tự |
| Bấm Đăng nhập báo "Không kết nối được máy chủ" | Đổi địa chỉ API mà chưa build lại, hoặc địa chỉ trang chưa có trong `CORS_ALLOWED_ORIGINS` | Xem mục 4 |
| Không tải được image `pgsty/silo` | Mạng chặn Docker Hub, hoặc phiên bản đó bị gỡ | Đặt `MINIO_IMAGE=` trong file `.env` ở `E:\thesis` thành image khác tương thích MinIO |

**Đã từng chạy bản cũ của bạn ấy trên máy này:** volume cũ vẫn còn, mật khẩu trong đó khác file mới nên sẽ gặp đúng lỗi `password authentication failed`. Nếu chỉ là dữ liệu thử thì gõ `docker compose down -v` một lần cho sạch.

## 7. Bộ Docker này khác bản của bạn ấy chỗ nào

| Bản của bạn ấy | Đã sửa | Lý do |
|---|---|---|
| Phải tự gõ biến `APP_ENVIRONMENT` thì mới chạy | Mặc định là `production` | Để đúng một lệnh là chạy |
| Kho ảnh lấy ở `dhi.io/minio` | Đổi sang `pgsty/silo` | Kho `dhi.io` bắt đăng nhập và trả phí. MinIO đã ngừng phát hành image miễn phí, silo là bản cộng đồng giữ tiếp |
| PostgreSQL mở cổng 5432 | Không mở | Không ai ở ngoài cần vào thẳng database |
| Cổng 3000, 3001 mở cho cả mạng | Chỉ mở cho chính máy này, muốn rộng hơn thì bật ở mục 4 | Quán cà phê, ký túc xá dùng chung Wi-Fi thì người lạ cũng vào được |
| App vào database bằng tài khoản chủ | Thêm tài khoản riêng `thesis_app` ít quyền hơn | Tài khoản này không sửa được bảng, không tắt được khoá giữ sổ kho. App lỡ bị chiếm thì sổ vẫn còn |
| Không có kiểm tra sức khoẻ cho backend, frontend | Có | `docker compose ps` nhìn là biết phần nào hỏng |
| Ảnh sản phẩm được Next.js chuyển thẳng từ kho ra | Đi qua `frontend/app/files/[...path]/route.ts` | Cách cũ làm mất các header bảo vệ, phát hiện lúc chạy thử |

## 8. Đã thử những gì, chưa thử những gì

Đã thử trên máy Linux của mình, bằng Docker thật:

- Build hai image, bật đủ năm phần, đăng nhập, tải ảnh, bán hàng bằng trình duyệt.
- Khởi động lại backend, tắt hẳn rồi bật lại: dữ liệu còn, vẫn đang đăng nhập.
- Mở bằng địa chỉ mạng nội bộ theo đúng mục 4.
- Sao lưu, xoá sạch, khôi phục lại theo đúng mục 5 (phần database).
- Gây ra lần lượt sáu lỗi đầu ở mục 6 để chắc thông báo đúng như đã ghi.

Chưa thử được:

- Máy thử không vào được Docker Hub, nên các image nền (`postgres`, `redis`, `node`, `eclipse-temurin`, `maven`, `silo`) là bản tự dựng cùng tên, cùng phiên bản chính. Bước tải thư viện Java trong lúc build cũng chưa chạy thật. Riêng image kho ảnh thì mình đã xem trên trang Docker Hub: phiên bản đang ghi trong `docker-compose.yaml` có thật, có cả bản cho máy Intel/AMD và máy ARM.
- Chưa chạy trên Windows, và chưa chép thử ảnh từ kho ảnh thật.

Vì vậy lần đầu chạy trên máy bạn nên xem kỹ `docker compose ps` và log. Có lỗi gì lạ thì chép nguyên dòng lỗi lại.

## 9. Nạp dữ liệu mẫu để bấm thử

Bấm đúp `extend\du-lieu-mau\nap-du-lieu-mau.cmd`. File này tự bật app, nạp dữ liệu rồi mở trình duyệt.

Nạp xong có một cửa hàng giả với 74 sản phẩm, khoảng 900 đơn trong 6 tháng tính lùi từ hôm nay, vài chục phiếu nhập, có đơn huỷ, đơn còn nợ, hàng sắp hết, hàng bán chậm và một món tồn âm. Doanh thu giữ dưới 1 tỷ đồng một năm cho hợp với quán nhỏ và sổ S1a.

| Số điện thoại | Tên | Vai trò | Mã PIN |
|---|---|---|---|
| 0900000001 | Bố | Chủ | 2580 |
| 0900000002 | Mẹ | Chủ | 1368 |
| 0900000003 | Con gái | Chủ | 7913 |
| 0900000004 | Nhân viên A | Nhân viên | 4826 |

Mật khẩu chung: `quanmau2026`.

**Máy chỉ có MySQL thì sao?** Không phải cài thêm gì. PostgreSQL nằm sẵn trong hộp `postgres` của Docker, chạy riêng, không đụng tới MySQL trên máy. Muốn gõ SQL thì dùng `docker compose exec postgres psql -U thesis thesis`.

**Trước khi dùng thật** phải xoá dữ liệu mẫu, vì mật khẩu ở trên ai cũng biết. Gõ `docker compose down -v` rồi `docker compose up -d`. Lệnh này xoá **mọi** dữ liệu trong app, nên làm trước khi nhập hàng thật. Sổ kho không cho xoá dòng, vì vậy không có cách xoá riêng cửa hàng mẫu.

Đã thử: nạp với 70 ngày giờ khác nhau, chạy các lệnh trong file bằng Docker trên máy Linux, so số thống kê trên app với số cộng tay trong database. Chưa bấm thử file `.cmd` trên Windows.
