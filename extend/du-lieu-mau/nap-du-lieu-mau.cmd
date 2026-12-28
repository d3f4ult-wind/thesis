@echo off
REM ==========================================================================================
REM  nap-du-lieu-mau.cmd  -  BAM DUP de nap du lieu mau vao app (ban chay bang Docker)
REM  Viet tieng Viet KHONG DAU de cua so lenh tren moi may Windows deu doc dung.
REM
REM  File nay lam bon viec:
REM    1. Bat app neu chua bat. Lan dau phai tai va dong goi nen lau
REM    2. Chep file du-lieu-mau.sql vao hop PostgreSQL
REM    3. Chay file do. Da nap roi thi no tu dung, khong nap lai
REM    4. Mo trinh duyet
REM
REM  May KHONG can cai PostgreSQL. MySQL dang co tren may khong lien quan, cu de yen.
REM  Muon xoa het de lam lai:  docker compose down -v   (xoa MOI du lieu trong app)
REM ==========================================================================================

REM setlocal: thay doi trong file nay khong anh huong cua so lenh khac
setlocal

REM chcp 65001: doi cua so sang UTF-8 de doc duoc chu co dau ma PostgreSQL in ra
chcp 65001 >nul

REM %~dp0 = thu muc chua chinh file nay. Lui hai cap ("..\..") la thu muc goc cua du an
cd /d "%~dp0..\.."

echo.
echo   NAP DU LIEU MAU - chi dung de thu
echo.
echo   Mat khau cua cac tai khoan mau ghi san trong file, ai doc cung biet.
echo   KHONG nap vao may quan dang ban that.
echo.
echo   Bam phim bat ky de tiep tuc. Muon thoi thi dong cua so nay.
pause >nul

REM "docker info" bao loi khi Docker Desktop chua chay. ">nul 2>&1" nghia la khong in gi ra
docker info >nul 2>&1
if errorlevel 1 goto chua_bat_docker

if not exist "backend\.env.production" goto thieu_env

echo.
echo   [1/3] Bat app va doi toi khi san sang. Lan dau co the rat lau...
docker compose up -d --build --wait
if errorlevel 1 goto loi

echo.
echo   [2/3] Chep file du lieu vao hop PostgreSQL...
docker compose cp extend/du-lieu-mau/du-lieu-mau.sql postgres:/tmp/du-lieu-mau.sql
if errorlevel 1 goto loi

echo.
echo   [3/3] Nap du lieu...
REM sh -c "..." chay mot cau lenh BEN TRONG hop. POSTGRES_USER, POSTGRES_DB la bien co san trong hop do
docker compose exec -T postgres sh -c "psql -X -q -v ON_ERROR_STOP=1 -U $POSTGRES_USER -d $POSTGRES_DB -f /tmp/du-lieu-mau.sql"
if errorlevel 1 goto loi

echo.
echo   XONG. Mat khau chung cua bon tai khoan:  quanmau2026
echo.
echo     0900000001   Bo            Chu         PIN 2580
echo     0900000002   Me            Chu         PIN 1368
echo     0900000003   Con gai       Chu         PIN 7913
echo     0900000004   Nhan vien A   Nhan vien   PIN 4826
echo.
start "" http://localhost:3001
goto het

:chua_bat_docker
echo.
echo   [LOI] Docker chua chay. Mo Docker Desktop, doi no bao "running" roi bam dup lai file nay.
goto het

:thieu_env
echo.
echo   [LOI] Thieu file backend\.env.production. Cach tao: xem extend\CHAY_BANG_DOCKER.md, muc 6.
goto het

:loi
echo.
echo   [LOI] Chua nap duoc, doc dong loi ngay phia tren.
echo   - Ghi "da co tai khoan": du lieu mau nap tu truoc roi, cu mo http://localhost:3001 ma dung.
echo   - Backend khong len: go "docker compose logs backend" de xem vi sao.
echo   - Cac loi khac: tra bang o muc 6 cua extend\CHAY_BANG_DOCKER.md.

:het
echo.
pause
