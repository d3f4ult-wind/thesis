@echo off
REM ==================================================================================
REM  chay-thu.bat  -  CHAY THU ung dung QLBH (ban refactor E:\thesis) trong cua so dong lenh
REM  (CACH 1: may o quan). File .bat viet tieng Viet KHONG DAU de cmd.exe doc dung tren moi may Windows.
REM
REM  Dung khi: demo nhanh tren may nay, hoac kiem tra truoc khi cai dich vu (qlbh-service.xml).
REM  DONG cua so nay = TAT ung dung. Chay that hang ngay thi dung DICH VU, khong dung file nay.
REM
REM  Cach dung: dat file nay trong C:\QLBH\ (cung cho voi qlbh.jar, thu muc frontend\ va thu muc jre\),
REM  sua cac dong "set" ben duoi (gia tri DOI_...), roi bam dup chuot.
REM  Mo trinh duyet TREN CHINH MAY NAY: http://localhost:8080
REM  Ung dung chi nghe 127.0.0.1 (server.address) nen may khac trong Wi-Fi KHONG vao duoc - co y nhu vay.
REM  Dien thoai vao qua Cloudflare Tunnel: xem deploy\HUONG_DAN_APP_VA_TU_XA.md
REM
REM  BAO MAT: file chua mat khau, nen chay thu xong thi xoa mat khau trong file (hoac xoa file).
REM ==================================================================================

REM setlocal: cac bien "set" ben duoi chi ton tai trong lan chay nay, khong ghi vao Windows.
setlocal

REM %~dp0 = thu muc chua chinh file .bat nay (co dau \ o cuoi), vi du C:\QLBH\
cd /d "%~dp0"

REM set "TEN=gia tri": dau nhay bao CA cau lenh de ky tu dac biet trong gia tri khong bi cmd hieu sai.
REM Ten bien giong backend\.env.example cua ban refactor.
set "PORT=8080"
set "APP_ENV=production"
set "MYSQL_HOST=localhost:3306"
set "MYSQL_DATABASE=qlbh"
set "MYSQL_USER=qlbh_app"
set "MYSQL_PASSWORD=DOI_MAT_KHAU_QLBH_APP"
REM Khoa ky JWT: chuoi ngau nhien dai hon 32 ky tu (lenh tao o HUONG_DAN_WINDOWS.md muc 4).
set "JWT_SECRET=DOI_CHUOI_NGAU_NHIEN_64_KY_TU"
REM Cookie chi di qua HTTPS; http://localhost van dang nhap duoc (trinh duyet coi localhost la an toan).
set "COOKIE_SECURE=true"
REM Thu muc giao dien, tinh tu thu muc hien tai (C:\QLBH\frontend).
set "FRONTEND_DIR=frontend"
REM Tai khoan ADMIN chi duoc tao khi bang account con trong (lan chay dau tien). So dien thoai 9-11 chu so.
set "APP_ADMIN_PHONE=DOI_SO_DIEN_THOAI_ADMIN"
set "APP_ADMIN_PASSWORD=DOI_MAT_KHAU_ADMIN_LAN_DAU"

REM Kiem tra du file truoc khi chay. "exit /b 1" = thoat file .bat voi ma loi 1.
if not exist "%~dp0jre\bin\java.exe" (
  echo [LOI] Khong thay %~dp0jre\bin\java.exe - hay giai nen JRE 25 vao thu muc jre truoc.
  pause
  exit /b 1
)
if not exist "%~dp0qlbh.jar" (
  echo [LOI] Khong thay %~dp0qlbh.jar - hay chep file jar da build vao day truoc.
  pause
  exit /b 1
)
if not exist "%~dp0frontend\index.html" (
  echo [LOI] Khong thay %~dp0frontend\index.html - hay chep thu muc E:\thesis\frontend vao day truoc.
  pause
  exit /b 1
)

echo Dang chay QLBH... Mo trinh duyet tren may nay: http://localhost:8080  - Dong cua so nay de tat ung dung.
REM Tham so sau ten file jar giong the arguments trong qlbh-service.xml (giai thich chi tiet o do).
"%~dp0jre\bin\java.exe" -Xmx768m -jar "%~dp0qlbh.jar" --server.address=127.0.0.1 --server.forward-headers-strategy=native --spring.jpa.show-sql=false --springdoc.api-docs.enabled=false --springdoc.swagger-ui.enabled=false

REM Ung dung dung (vi loi hoac Ctrl+C) thi giu cua so lai de doc thong bao loi.
pause
endlocal
