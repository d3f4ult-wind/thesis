# CÁCH 1 – Cài trên máy tính Windows ở quán – bản refactor `E:\thesis`

> Đọc `deploy/README.md` trước để biết khi nào nên chọn cách này. Hướng dẫn cho Windows 10/11 64-bit.
> Kết quả: máy quán chạy MySQL 8.4 + ứng dụng QLBH như **dịch vụ Windows** (tự bật cùng máy, tự chạy lại khi lỗi).
> Ứng dụng **chỉ nghe `127.0.0.1`**: trên máy quán mở `http://localhost:8080`; điện thoại (trong quán hay đi giao hàng xa) vào bằng
> `https://banhang.<tên-miền>` qua Cloudflare Tunnel – làm tiếp `HUONG_DAN_APP_VA_TU_XA.md` sau khi xong file này.

```
Trình duyệt trên máy quán ──http://localhost:8080──┐
                                                    ▼
Điện thoại ──HTTPS──▶ Cloudflare ══đường hầm══▶ [cloudflared] ──▶ [dịch vụ "qlbh" (java.exe) 127.0.0.1:8080]
 (4G/Wi-Fi)          (Access: OTP email)        (trên máy quán)              │ localhost:3306
                                                                             ▼
                                         [dịch vụ MySQL84 127.0.0.1:3306] ──sao-luu.ps1 (21:30)──▶ C:\QLBH-SaoLuu (+ USB/Drive, mã hoá age)
```

**Khác bản viết cho code gốc** (`E:\DoAnTotNghiepWeb\deploy`): Java **25**; giao diện là thư mục `frontend\` đặt cạnh file jar (không nằm trong jar);
biến môi trường `MYSQL_*`, `JWT_SECRET`, `COOKIE_SECURE`, `APP_ADMIN_PHONE/PASSWORD`; đăng nhập bằng **số điện thoại**; bảng tài khoản `account`;
ứng dụng không mở cổng 8080 ra mạng Wi-Fi nữa.

## ⚠️ Đọc trước: 3 giới hạn của cách này
1. **PC tắt / mất điện / mất Internet = điện thoại không dùng được** (chỉ PC còn bán được qua `localhost` khi mất Internet).
2. **PC này là máy duy nhất giữ dữ liệu đang chạy**: Windows tự khởi động lại để cập nhật thì mọi người phải đăng nhập lại (phiên đăng nhập nằm trong
   bộ nhớ của ứng dụng). Đặt giờ hoạt động (Active hours) trong Windows Update cho trùng giờ bán hàng.
3. **Máy quán hỏng ổ cứng = mất dữ liệu** nếu không có bản sao **ngoài máy** (mục 8, USB hoặc thư mục Google Drive/OneDrive).

---

## 0. Chuẩn bị trên máy dev
```powershell
cd E:\thesis\backend
.\mvnw.cmd package          # chạy toàn bộ test (cần MySQL của máy dev như mọi lần) + đóng gói; cần BUILD SUCCESS
dir target\*.jar            # -> backend-0.0.1-SNAPSHOT.jar (jar "béo": chứa sẵn Tomcat, Spring, thư viện – KHÔNG chứa giao diện)
```
Chép sang USB để mang ra máy quán:
- `E:\thesis\backend\target\backend-0.0.1-SNAPSHOT.jar`
- **cả thư mục** `E:\thesis\frontend\` (8 trang HTML, `js\`, `css\`, `assets\` – biểu tượng app và các thư viện đặt sẵn trong `assets\vendor\`)
- thư mục `E:\thesis\deploy\windows\`

**KHÔNG chép** `E:\thesis\backend\.env` (cấu hình + mật khẩu của máy dev) sang máy quán.

## 1. Chuẩn bị máy quán
- Windows 10/11 **64-bit**, RAM ≥ 4 GB, ổ còn trống ≥ 5 GB. Tài khoản Windows có quyền **Administrator** để cài đặt, **có mật khẩu**
  (không để tự đăng nhập) – vì mã hoá ổ đĩa ở mục 9 dựa vào mật khẩu Windows.
- Nhân viên dùng **tài khoản Windows thường** (Standard user), không dùng tài khoản Administrator để bán hàng.
- Không cho máy ngủ khi cắm điện (PowerShell **Run as administrator**):
  ```powershell
  powercfg /change standby-timeout-ac 0
  powercfg /change hibernate-timeout-ac 0
  ```
- Đặt *Active hours* của Windows Update theo giờ bán hàng (Settings → Windows Update → Advanced options) để máy không tự khởi động lại giữa giờ bán.
- Nên có **UPS** (bộ lưu điện): mất điện đột ngột lúc đang ghi dữ liệu là nguyên nhân hỏng CSDL thường gặp.

## 2. Cài MySQL 8.4 LTS
(MySQL 8.0 đã hết hỗ trợ từ 04/2026 – dùng dòng 8.4 LTS.)
1. Trang tải MySQL Community Server → chọn **8.4.x LTS**, *Microsoft Windows*, gói **MSI Installer** (64-bit) → cài.
2. Cuối cài đặt mở **MySQL Configurator**:
   - *Config Type*: Development Computer (máy dùng chung việc khác) hoặc Server Computer; *Port* 3306.
   - **Bỏ chọn** *Open Windows Firewall ports for network access* (MySQL chỉ cần dùng trong máy).
   - Đặt **mật khẩu root** mạnh, ghi vào trình quản lý mật khẩu.
   - *Windows Service*: tên **`MySQL84`**, *Start the MySQL Server at System Startup*, chạy bằng *Standard System Account*.
3. Chỉ cho MySQL nghe trong máy: mở Notepad **bằng quyền admin**, mở `C:\ProgramData\MySQL\MySQL Server 8.4\my.ini`
   (thư mục ProgramData bị ẩn – gõ thẳng đường dẫn), dưới dòng `[mysqld]` thêm:
   ```ini
   bind-address=127.0.0.1
   mysqlx-bind-address=127.0.0.1
   ```
   Lưu, rồi (PowerShell admin): `Restart-Service MySQL84`.
   **Kiểm tra:** `netstat -ano | findstr :3306` → chỉ thấy `127.0.0.1:3306`, không có `0.0.0.0:3306`.

## 3. Tạo CSDL + 2 tài khoản MySQL ít quyền
1. Chép `tao-user-mysql.sql` vào `C:\QLBH\`, mở bằng Notepad, **thay 2 mật khẩu `DOI_...`** (chỉ chữ + số, ≥ 16 ký tự).
2. PowerShell (nhập mật khẩu root khi được hỏi):
   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p -e "source C:/QLBH/tao-user-mysql.sql"
   ```
   **Kiểm tra:** cuối kết quả in 2 khối `GRANT ...` cho `qlbh_app` (ALL trên `qlbh`.*) và `qlbh_backup` (SELECT, LOCK TABLES, SHOW VIEW, TRIGGER).
   (Đã thử: tài khoản `'qlbh_app'@'localhost'` đăng nhập được qua TCP `127.0.0.1` và kết nối tự dùng TLS.)
3. Xoá mật khẩu trong file `.sql` (đã nằm trong MySQL, không cần giữ ở file).

## 4. Dựng thư mục `C:\QLBH`
| Đặt file | Lấy từ đâu |
|---|---|
| `C:\QLBH\qlbh.jar` | file `backend-0.0.1-SNAPSHOT.jar` ở bước 0, **đổi tên** thành `qlbh.jar` |
| `C:\QLBH\frontend\` | **nguyên thư mục** `E:\thesis\frontend` (phải thấy `C:\QLBH\frontend\index.html`) |
| `C:\QLBH\jre\` | Trang tải Eclipse Temurin (Adoptium) → **Temurin 25 LTS**, Windows x64, **JRE**, gói **.zip** → giải nén, đổi tên thư mục `jdk-25…-jre` thành `jre` |
| `C:\QLBH\qlbh-service.exe` | Trang phát hành WinSW trên GitHub → bản **v2.12.0** → tải `WinSW-x64.exe` → **đổi tên** thành `qlbh-service.exe` |
| `C:\QLBH\qlbh-service.xml` | `deploy\windows\qlbh-service.xml` → mở Notepad, thay các giá trị `DOI_...` |
| `C:\QLBH\chay-thu.bat` | `deploy\windows\chay-thu.bat` (sửa các dòng `set`, chỉ để chạy thử) |

Trong `qlbh-service.xml` (và `chay-thu.bat`) cần điền:
- `MYSQL_PASSWORD` = mật khẩu `qlbh_app` ở bước 3.
- `JWT_SECRET` = chuỗi ngẫu nhiên 64 ký tự, tạo bằng PowerShell:
  ```powershell
  # 32 byte ngẫu nhiên từ bộ sinh số ngẫu nhiên an toàn mật mã của Windows -> 64 ký tự hex
  $b = New-Object byte[] 32; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
  ($b | ForEach-Object { $_.ToString('x2') }) -join ''
  ```
- `APP_ADMIN_PHONE` = số điện thoại dùng để đăng nhập ADMIN (**9–11 chữ số**); `APP_ADMIN_PASSWORD` = mật khẩu lần đầu (12–40 ký tự).
- `APP_SHOP_*` nếu muốn in tên/địa chỉ/mã số thuế hộ kinh doanh lên sổ S1a-HKD; `APP_SHOP_PHONE`, `APP_SHOP_DESCRIPTION`
  (thêm 21/12/2026) cùng tên + địa chỉ được in ở đầu **hoá đơn bán hàng** (để trống thì hoá đơn in dòng chấm để ghi tay).

Các giá trị đã đặt sẵn, **không sửa**: `PORT=8080`, `APP_ENV=production`, `MYSQL_HOST=localhost:3306`, `COOKIE_SECURE=true`,
`FRONTEND_DIR=frontend` (tính từ thư mục làm việc `C:\QLBH`), và trong `<arguments>`: `--server.address=127.0.0.1` (chỉ máy này vào được),
tắt Swagger, tắt in câu SQL. Giải thích từng tham số nằm ngay trong file XML.

**Kiểm tra:** `C:\QLBH\jre\bin\java.exe -version` → in `openjdk version "25...`.

## 5. Chạy thử (demo nhanh, chưa cài dịch vụ)
Bấm đúp `C:\QLBH\chay-thu.bat`. Chờ dòng `Started BackendApplication` và `Đã tạo tài khoản ADMIN '…'`.
Lần chạy đầu ứng dụng tự tạo bảng (Flyway chạy lần lượt các file `V000x`) và tài khoản ADMIN.
Mở trình duyệt **trên máy quán** `http://localhost:8080` → tự chuyển tới trang đăng nhập → đăng nhập bằng **số điện thoại** ADMIN + mật khẩu lần đầu.

**Kiểm tra bảo mật ngay lúc chạy thử** (PowerShell thường):
```powershell
netstat -ano | findstr :8080          # chỉ thấy 127.0.0.1:8080 – KHÔNG có 0.0.0.0:8080
curl.exe -s -o NUL -w "%{http_code}`n" http://localhost:8080/swagger-ui.html     # 404 = Swagger đã tắt
curl.exe -s -o NUL -w "%{http_code}`n" http://localhost:8080/assets/manifest.json # 200 = điện thoại cài được "app"
```
Trong trình duyệt: F12 → Application → Cookies → `http://localhost:8080` → có `refresh_token` với **HttpOnly** và **Secure** đã tích
(chứng tỏ `COOKIE_SECURE=true` vẫn đăng nhập được trên localhost; nếu không thấy cookie, xem mục 12).

Đóng cửa sổ = tắt ứng dụng. Chạy thử xong: **xoá mật khẩu trong `chay-thu.bat`** (hoặc xoá file).

## 6. Cài thành dịch vụ Windows (chạy thật)
PowerShell **Run as administrator**:
```powershell
cd C:\QLBH
Get-Service MySQL*                 # xem đúng tên dịch vụ MySQL; khác "MySQL84" thì sửa thẻ <depend> trong XML
.\qlbh-service.exe install         # đăng ký dịch vụ "qlbh"
.\qlbh-service.exe start
.\qlbh-service.exe status          # -> Started / Active (running)
Get-Content C:\QLBH\logs\qlbh-service.out.log -Tail 30 -Encoding UTF8   # log ứng dụng
```
**Kiểm tra:** khởi động lại máy, KHÔNG đăng nhập Windows, từ điện thoại mở địa chỉ Tunnel (sau khi làm `HUONG_DAN_APP_VA_TU_XA.md`) → vẫn vào được.
Dừng/chạy lại: `Stop-Service qlbh` / `Start-Service qlbh` / `Restart-Service qlbh`. Gỡ: `.\qlbh-service.exe uninstall`.
Lưu ý: khởi động lại dịch vụ = **mọi người phải đăng nhập lại** (phiên đăng nhập 7 ngày lưu trong bộ nhớ ứng dụng) – cũng là cách
"đá tất cả ra" khi nghi bị lộ mật khẩu/mất điện thoại.

**Khoá quyền thư mục** (file XML chứa mật khẩu CSDL + khoá JWT) – làm SAU khi chạy thử xong, PowerShell admin:
```powershell
icacls C:\QLBH /inheritance:r /grant:r "*S-1-5-32-544:(OI)(CI)F" "*S-1-5-18:(OI)(CI)F"
```
`*S-1-5-32-544` = nhóm Administrators, `*S-1-5-18` = SYSTEM (dùng mã SID nên chạy được cả trên Windows tiếng Việt).
Từ giờ tài khoản Windows thường không đọc được `C:\QLBH`. Khi mở thư mục bằng File Explorer mà Windows hỏi
*"You don't currently have permission… Continue"* thì **đừng bấm Continue** (nó sẽ cấp quyền vĩnh viễn cho tài khoản đó) –
sửa file bằng Notepad chạy quyền admin: `Start-Process notepad C:\QLBH\qlbh-service.xml -Verb RunAs`.

**Đăng nhập lần đầu & bàn giao tài khoản:**
1. ADMIN → menu tài khoản → **Đổi mật khẩu** ngay.
2. ADMIN tạo tài khoản cho bố, mẹ, con gái (CHỦ) và nhân viên: mỗi người đăng nhập bằng **SĐT của mình**, mật khẩu riêng **≥ 12 ký tự**
   (ứng dụng chặn dưới 8 ký tự và các mật khẩu dễ đoán – quy định khi bàn giao nên chặt hơn) + **PIN riêng**.
3. Xoá giá trị `APP_ADMIN_PASSWORD` trong XML (`value=""`) rồi `Restart-Service qlbh`.
4. CSDL thật **trống** (không dùng profile `demo`): nhập danh mục, nhà cung cấp, sản phẩm, tồn đầu kỳ.

## 7. Điện thoại & truy cập từ xa
Ứng dụng cố ý **không** mở cổng 8080 cho mạng Wi-Fi. Điện thoại (kể cả đang đứng trong quán) dùng địa chỉ HTTPS của Cloudflare Tunnel:
làm theo `HUONG_DAN_APP_VA_TU_XA.md` (khoảng 30–45 phút, cần tên miền đã đưa về Cloudflare). Ở đó có cả cách cài "app" lên màn hình chính,
và giải thích vì sao không dùng `http://<IP máy quán>:8080` như bản hướng dẫn cũ.

## 8. Sao lưu hằng ngày
1. Tạo thư mục `C:\QLBH\sao-luu\`, chép vào: `sao-luu.ps1`, `mysql-sao-luu.cnf.example` → đổi tên thành `mysql-sao-luu.cnf`,
   điền mật khẩu `qlbh_backup` (bước 3).
2. (Khuyến nghị) **Bản ra ngoài máy, có mã hoá:** tải `age-…-windows-amd64.zip` từ trang phát hành chính thức của age, giải nén vào
   `C:\QLBH\sao-luu\age\`; tạo khoá: `C:\QLBH\sao-luu\age\age-keygen.exe -o D:\khoa-bi-mat-age.txt` (lưu ra **USB**, không để trong
   `C:\QLBH`) → chép dòng `Public key: age1...`. Cất khoá bí mật 2 nơi – **mất khoá = không mở được bản sao lưu mã hoá**.
   Chọn nơi chứa bản ngoài máy: ổ USB cắm thường trực (ví dụ `E:\QLBH-SaoLuu`) hoặc một thư mục được Google Drive/OneDrive
   đồng bộ (ví dụ `C:\QLBH-SaoLuu-Ngoai`, rồi cài ứng dụng Google Drive cho máy tính và chọn sao lưu thư mục này).
3. Chạy tay 1 lần (PowerShell admin):
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File C:\QLBH\sao-luu\sao-luu.ps1 -ThuMucNgoai 'C:\QLBH-SaoLuu-Ngoai' -AgeKhoaCongKhai 'age1...'
   ```
   **Kiểm tra:** `C:\QLBH-SaoLuu\qlbh_YYYY-MM-DD_HHmm.zip` và `C:\QLBH-SaoLuu-Ngoai\...zip.age`; nhật ký `C:\QLBH-SaoLuu\nhat-ky-sao-luu.txt`.
4. Lập lịch 21:30 hằng ngày, chạy bằng tài khoản **SYSTEM** (đọc được thư mục đã khoá quyền; chạy cả khi chưa ai đăng nhập):
   ```powershell
   $a = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -ExecutionPolicy Bypass -File C:\QLBH\sao-luu\sao-luu.ps1 -ThuMucNgoai C:\QLBH-SaoLuu-Ngoai -AgeKhoaCongKhai age1..."
   $t = New-ScheduledTaskTrigger -Daily -At 9:30pm
   $s = New-ScheduledTaskSettingsSet -StartWhenAvailable
   Register-ScheduledTask -TaskName "QLBH - Sao luu" -Action $a -Trigger $t -Settings $s -User "SYSTEM" -RunLevel Highest
   ```
   Chạy thử ngay: `Start-ScheduledTask "QLBH - Sao luu"` rồi xem nhật ký.
   Khoá quyền thư mục sao lưu trong máy: `icacls C:\QLBH-SaoLuu /inheritance:r /grant:r "*S-1-5-32-544:(OI)(CI)F" "*S-1-5-18:(OI)(CI)F"`
   (thư mục bản ngoài máy không cần khoá vì file đã mã hoá).
5. **Khôi phục THỬ mỗi tháng** (không đụng dữ liệu thật):
   ```powershell
   Expand-Archive C:\QLBH-SaoLuu\qlbh_2026-12-20_2130.zip -DestinationPath C:\QLBH-SaoLuu\thu
   & "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p --default-character-set=utf8mb4
   ```
   Tại dấu nhắc `mysql>` gõ lần lượt:
   ```sql
   CREATE DATABASE qlbh_khoi_phuc_thu CHARACTER SET utf8mb4;
   USE qlbh_khoi_phuc_thu;
   SOURCE C:/QLBH-SaoLuu/thu/qlbh_2026-12-20_2130.sql;
   SELECT COUNT(*) FROM account;  SELECT COUNT(*) FROM qlbh.account;          -- 2 số phải khớp
   SELECT COUNT(*) FROM sales_order;  SELECT COUNT(*) FROM qlbh.sales_order;  -- khớp (hoặc gần khớp nếu sau đó còn bán thêm)
   DROP DATABASE qlbh_khoi_phuc_thu;
   exit
   ```
   Rồi xoá thư mục `C:\QLBH-SaoLuu\thu`. Bản `.zip.age` thì giải mã trước:
   `C:\QLBH\sao-luu\age\age.exe -d -i D:\khoa-bi-mat-age.txt -o C:\QLBH-SaoLuu\thu.zip <file>.zip.age`.
6. **Khôi phục THẬT** (dữ liệu hỏng): chạy `sao-luu.ps1` một lần (giữ trạng thái hiện tại) → `Stop-Service qlbh` → vào `mysql` như trên:
   `DROP DATABASE qlbh; CREATE DATABASE qlbh CHARACTER SET utf8mb4; USE qlbh; SOURCE C:/.../qlbh_....sql; exit` → `Start-Service qlbh`.
   (Quyền của `qlbh_app` vẫn còn sau khi xoá/tạo lại CSDL cùng tên.)

## 9. Mã hoá ổ đĩa của máy quán (bắt buộc nếu máy có thể bị mang đi)
CSDL MySQL là các file trong `C:\ProgramData\MySQL\...`: ai tháo được ổ cứng là đọc được tên/SĐT khách, doanh thu. Mật khẩu và PIN thì an toàn
(chỉ có mã băm bcrypt), nhưng **phần còn lại phải nhờ mã hoá ổ đĩa**:
- **Windows Pro/Enterprise/Education:** bật **BitLocker** cho ổ C: (Settings → Privacy & security → Device encryption, hoặc Control Panel →
  BitLocker Drive Encryption). **Windows Home:** dùng **Device Encryption** (cũng là BitLocker, bật tự động khi đăng nhập bằng tài khoản Microsoft;
  máy dùng tài khoản cục bộ thì vào Settings → Privacy & security → Device encryption để bật – mục này chỉ hiện khi máy đủ điều kiện, xem
  *System Information* → *Device Encryption Support*).
- **Lưu khoá khôi phục (recovery key)** ra ngoài máy: tài khoản Microsoft của chủ quán, hoặc in giấy cất tủ. Mất khoá + hỏng Windows = mất dữ liệu.
- Kiểm tra (PowerShell admin): `manage-bde -status C:` → *Protection Status: Protection On*, *Encryption Method: XTS-AES 128* (hoặc 256).
- Vì máy phải tự khởi động lại sau mất điện mà không ai gõ mã, dùng chế độ mặc định **TPM** (không đặt PIN trước khi khởi động). Khi đó lớp
  bảo vệ tiếp theo là **mật khẩu Windows** (mục 1) + mật khẩu ứng dụng + mật khẩu MySQL.
- (Không cần thêm) MySQL có tính năng mã hoá từng bảng (InnoDB data-at-rest encryption với keyring) – nhưng file khoá nằm ngay trên cùng máy,
  nên khi đã mã hoá cả ổ đĩa thì tăng rất ít an toàn mà tăng độ phức tạp sao lưu/khôi phục.

## 10. "Đóng gói thành file .exe" là gì? (câu đồng nghiệp gợi ý)
- **jpackage** (có sẵn trong JDK 25 của máy dev) đóng ứng dụng Java + một bản Java runtime thành thư mục có file `QLBH.exe`,
  máy quán **không cần cài Java**:
  ```powershell
  mkdir E:\build-exe\input ; copy E:\thesis\backend\target\backend-0.0.1-SNAPSHOT.jar E:\build-exe\input\
  jpackage --type app-image --name QLBH --input E:\build-exe\input --main-jar backend-0.0.1-SNAPSHOT.jar --dest E:\build-exe\dist --win-console
  # -> E:\build-exe\dist\QLBH\QLBH.exe  (+ thư mục app\ và runtime\)
  ```
  `--type app-image` không cần cài thêm gì; `--type exe`/`msi` (bộ cài đặt) cần cài thêm WiX Toolset.
- **Nhưng exe vẫn chưa đủ:** nó **không chứa MySQL**, **không chứa thư mục `frontend\`** (bản refactor đọc giao diện từ thư mục ngoài – vẫn phải
  chép kèm và đặt `FRONTEND_DIR`), không tự chạy khi bật máy, ai đóng cửa sổ là tắt. Vì vậy hướng dẫn này dùng cách tương đương nhưng chắc chắn hơn:
  **JRE đi kèm trong `C:\QLBH\jre` (không cần cài Java) + WinSW biến lệnh chạy thành dịch vụ Windows** (`qlbh-service.exe` chính là "file exe" của ứng dụng).
- "App cho điện thoại" thì không cần exe/apk: xem `HUONG_DAN_APP_VA_TU_XA.md` (PWA).

## 11. Cập nhật phiên bản mới
```powershell
# Máy dev: .\mvnw.cmd package -> chép jar mới + thư mục frontend mới sang máy quán. Máy quán (PowerShell admin):
powershell -NoProfile -ExecutionPolicy Bypass -File C:\QLBH\sao-luu\sao-luu.ps1     # sao lưu trước
Stop-Service qlbh
Rename-Item C:\QLBH\qlbh.jar qlbh.jar.cu -Force          # giữ bản cũ để quay lui (xoá bản .cu cũ hơn nếu có)
Copy-Item D:\backend-0.0.1-SNAPSHOT.jar C:\QLBH\qlbh.jar
Rename-Item C:\QLBH\frontend frontend.cu                  # giao diện cũ (xoá thư mục frontend.cu cũ hơn nếu có)
Copy-Item D:\frontend C:\QLBH\frontend -Recurse
Start-Service qlbh
Get-Content C:\QLBH\logs\qlbh-service.out.log -Tail 40 -Encoding UTF8   # Flyway chạy migration mới (nếu có), "Started BackendApplication"
```
Nếu dùng Cloudflare Tunnel: vào Cloudflare dashboard → **Caching → Purge Everything** để điện thoại không nhận file JS/CSS cũ còn lưu ở
Cloudflare (hoặc tạo sẵn quy tắc không lưu đệm – `HUONG_DAN_APP_VA_TU_XA.md` mục 4). **Không bao giờ sửa file migration đã chạy.**

## 12. Xử lý sự cố
| Hiện tượng | Xem gì / làm gì |
|---|---|
| Dịch vụ không chạy | `C:\QLBH\logs\qlbh-service.err.log`, `.out.log`, `.wrapper.log` · sai tên `<depend>` (MySQL80 hay MySQL84?) · sai `MYSQL_PASSWORD` |
| Log báo `IllegalStateException` lúc khởi động | Đọc câu tiếng Việt ngay sau đó. `Chưa có tài khoản nào`: CSDL còn trống mà `APP_ADMIN_PHONE`/`APP_ADMIN_PASSWORD` để trống. `Cấu hình chưa an toàn`: còn để chữ mẫu `DOI_...`, khoá JWT ngắn, hoặc nối MySQL bằng root |
| Đăng nhập báo "sai nhiều lần", đúng mật khẩu cũng không vào được | Chờ hết giờ khoá (lần đầu 5 phút). Cần gấp: ADMIN đặt lại mật khẩu cho người đó (mở khoá luôn), hoặc `Restart-Service qlbh` |
| Log báo `Could not resolve placeholder 'PORT'` hoặc `'JWT_SECRET'` | Thiếu thẻ `<env>` tương ứng trong XML (bản refactor không có giá trị mặc định cho các biến này) |
| Đăng nhập báo lỗi hệ thống (mã E-…) | Log có `WeakKeyException` → `JWT_SECRET` ngắn hơn 32 ký tự (dùng lệnh tạo 64 ký tự ở mục 4) |
| Trang trắng / 404 khi mở `http://localhost:8080` | Thiếu `C:\QLBH\frontend\index.html` hoặc sai `FRONTEND_DIR` (phải là `frontend`, thư mục làm việc `C:\QLBH`) |
| Cứ ~15 phút lại bị đá về trang đăng nhập | Cookie `refresh_token` không lưu được: đang mở bằng `http://<IP>` thay vì `http://localhost` / địa chỉ `https://` (cookie có cờ Secure) |
| Cổng 8080 bị chiếm | `netstat -ano \| findstr :8080` → xem PID → `Get-Process -Id <PID>` |
| Trang hiện vỡ bố cục, menu không bấm được | Thiếu thư mục `C:\QLBH\frontend\assets\vendor\` (chép lại **cả** thư mục `frontend`), hoặc trình duyệt còn giữ file cũ: bấm Ctrl + F5 |
| Chữ tiếng Việt lỗi trong log | Mở log bằng `Get-Content ... -Encoding UTF8` hoặc Notepad (đã cấu hình `-Dstdout.encoding=UTF-8`) |
| Sao lưu báo lỗi | `C:\QLBH-SaoLuu\nhat-ky-sao-luu.txt` · Task Scheduler → History · sai mật khẩu trong `mysql-sao-luu.cnf` |
| Quên mật khẩu ADMIN (không còn ADMIN nào đăng nhập được) | Xem khung ngay dưới bảng |

**Đặt lại mật khẩu ADMIN bằng tay.** Mật khẩu tạm `DoiMatKhauNgay2026` – công khai trong tài liệu này nên **đăng nhập xong phải đổi ngay**.
Chuỗi `$2b$12$…` dưới đây là mã băm bcrypt (cost 12) của đúng mật khẩu đó (đã kiểm tra khớp; ứng dụng đọc được mọi chuỗi `$2a$/$2b$/$2y$`).
PowerShell: `& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p qlbh`, rồi **tại dấu nhắc `mysql>`** dán (thay số điện thoại ADMIN;
gõ ở dấu nhắc để PowerShell không hiểu nhầm các ký tự `$`):
```sql
UPDATE account SET pw_hashed = '$2b$12$CmWEA/bgHMPmtydZle.jZu0HDbLIGquAFavT6SpOaDmKlHWCqKCoW', session_version = session_version + 1 WHERE phone = '0900000000';
SELECT phone, LEFT(pw_hashed, 7) AS kieu_bam, is_active FROM account WHERE phone = '0900000000';
exit
```
Phải thấy `Query OK, 1 row affected`. Đăng nhập bằng mật khẩu tạm → **Đổi mật khẩu** ngay.

---
*Viết ngày 19/12/2026 cho bản refactor. `tao-user-mysql.sql` và tài khoản `localhost` qua TCP đã chạy kiểm tra với MySQL 8.0; `qlbh-service.xml`
là XML hợp lệ, các thẻ theo tài liệu WinSW v2.12.0; `chay-thu.bat` toàn ký tự ASCII, xuống dòng CRLF. Các script PowerShell/.bat **chưa chạy được
trong môi trường kiểm tra (không có Windows)** và **chưa chạy thử được ứng dụng** (môi trường thử không tải được thư viện Maven) – trước khi dùng
thật, kiểm tra cú pháp script bằng lệnh:*
`$e=$null; [System.Management.Automation.Language.Parser]::ParseFile('C:\QLBH\sao-luu\sao-luu.ps1',[ref]$null,[ref]$e) | Out-Null; $e`
*(không in gì = không lỗi cú pháp), rồi làm lần lượt các bước "Kiểm tra" ở trên.*
