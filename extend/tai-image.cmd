@echo off
REM ==========================================================================================
REM  tai-image.cmd  -  BAM DUP khi "docker compose up" bao loi EOF luc tai image
REM  Viet KHONG DAU de cua so lenh cua moi may Windows deu doc dung.
REM
REM  Voi tung image, file nay thu lan luot ba kho, kho nao tai duoc thi dung o do:
REM    1. Docker Hub          (kho goc)
REM    2. public.ecr.aws      (ban sao chinh thuc, dat o kho cua Amazon)
REM    3. mirror.gcr.io       (ban sao cua Google, chi co image pho bien)
REM  Tai tu kho 2, 3 thi dat lai dung ten goc, nen khong phai sua Dockerfile hay docker-compose.
REM  Tai roi thi bo qua, nen chay lai bao nhieu lan cung duoc.
REM ==========================================================================================
setlocal
cd /d "%~dp0.."

docker info >nul 2>&1
if errorlevel 1 goto chua_bat_docker

set THIEU=0
REM call :tai ten  = goi doan lenh :tai o cuoi file, %1 trong do la ten image
call :tai postgres:16-alpine
call :tai redis:8-alpine
call :tai maven:3.9-eclipse-temurin-25
call :tai eclipse-temurin:25-jre-alpine
call :tai node:24-alpine
if "%THIEU%"=="1" goto con_thieu

REM Kho anh san pham chi co tren Docker Hub va co the co o mirror.gcr.io
set SILO=pgsty/silo:RELEASE.2026-10-18T00-00-00Z
docker image inspect %SILO% >nul 2>&1
if not errorlevel 1 goto chay_du
echo.
echo === %SILO%
docker pull %SILO%
if not errorlevel 1 goto chay_du
docker pull mirror.gcr.io/%SILO%
if errorlevel 1 goto chay_thieu_anh
docker tag mirror.gcr.io/%SILO% %SILO%

:chay_du
echo.
echo   Du image. Dang dong goi va bat app...
docker compose up -d --build
if errorlevel 1 goto loi
goto xong

:chay_thieu_anh
echo.
echo   Chua tai duoc kho anh san pham. App van chay, chi khong tai anh san pham len duoc.
echo   Dang dong goi va bat app, bo qua kho anh...
docker compose up -d --build --no-deps postgres redis backend frontend
if errorlevel 1 goto loi

:xong
echo.
echo   XONG. Doi khoang mot phut roi mo http://localhost:3001
goto het

:con_thieu
echo.
echo   [LOI] Con image chua tai duoc tu ca ba kho, xem dong [CHUA DUOC] o tren.
echo   Hay doi sang mang khac, vi du 4G tu dien thoai, roi bam dup lai file nay.
goto het

:chua_bat_docker
echo   [LOI] Docker chua chay. Mo Docker Desktop, doi no san sang roi bam dup lai.
goto het

:loi
echo.
echo   [LOI] Bat app chua duoc. Chup lai khoang 20 dong cuoi o tren de hoi.

:het
echo.
pause
exit /b

:tai
docker image inspect %1 >nul 2>&1
if not errorlevel 1 (
  echo   [CO SAN] %1
  exit /b 0
)
echo.
echo === %1
docker pull %1
if not errorlevel 1 exit /b 0
echo   Docker Hub khong duoc, thu kho cua Amazon...
docker pull public.ecr.aws/docker/library/%1
if not errorlevel 1 (
  docker tag public.ecr.aws/docker/library/%1 %1
  exit /b 0
)
echo   Amazon khong duoc, thu kho cua Google...
docker pull mirror.gcr.io/library/%1
if not errorlevel 1 (
  docker tag mirror.gcr.io/library/%1 %1
  exit /b 0
)
echo   [CHUA DUOC] %1
set THIEU=1
exit /b 1
