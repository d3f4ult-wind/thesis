<#
=====================================================================================
sao-luu.ps1 – SAO LƯU CSDL QLBH trên máy Windows ở quán (CÁCH 1). Task Scheduler gọi mỗi ngày.

Script làm 4 bước:
  1) mysqldump CSDL qlbh ra file .sql bằng tài khoản qlbh_backup (chỉ có quyền ĐỌC; mật khẩu nằm trong file .cnf).
     --single-transaction: chụp ảnh nhất quán, KHÔNG khoá bảng -> vẫn bán hàng bình thường trong lúc sao lưu.
  2) Kiểm tra dòng cuối "-- Dump completed" (mysqldump chỉ ghi dòng này khi chạy HẾT), nén thành .zip.
  3) Giữ bản .zip trong $ThuMucLuu (cùng máy, dùng khi lỡ xoá nhầm dữ liệu); xoá bản cũ hơn $GiuSoNgay ngày.
  4) Nếu có $ThuMucNgoai (ổ USB, thư mục Google Drive/OneDrive...): chép thêm 1 bản RA NGOÀI máy (phòng hỏng ổ cứng,
     mất máy). Có $AgeKhoaCongKhai thì bản này được MÃ HOÁ bằng age -> .zip.age (khuyến nghị: bản rời máy phải mã hoá).

Chạy tay (PowerShell):
    powershell -NoProfile -ExecutionPolicy Bypass -File C:\QLBH\sao-luu\sao-luu.ps1
Đổi tham số khi chạy (không cần sửa file), ví dụ:
    ... -File C:\QLBH\sao-luu\sao-luu.ps1 -ThuMucNgoai 'G:\My Drive\QLBH-SaoLuu' -AgeKhoaCongKhai 'age1...'
Lập lịch hằng ngày: xem deploy\HUONG_DAN_WINDOWS.md (lệnh Register-ScheduledTask).
Mã thoát: 0 = thành công; 1 = LỖI (không có bản sao lưu mới); 2 = bản trong máy OK nhưng chép ra ngoài thất bại.

Lưu ý kỹ thuật: file lưu dạng UTF-8 CÓ BOM để Windows PowerShell 5.1 đọc đúng chữ tiếng Việt.
Không dùng toán tử ">" của PowerShell 5.1 để ghi bản dump (nó đổi file sang UTF-16 làm hỏng dữ liệu) –
mysqldump tự ghi file qua tuỳ chọn --result-file.
=====================================================================================
#>

# param(...): khai báo tham số của script, mỗi tham số có kiểu [string]/[int] và giá trị mặc định.
param(
    # Thư mục bin của MySQL (chứa mysqldump.exe)
    [string]$MysqlBin = 'C:\Program Files\MySQL\MySQL Server 8.4\bin',
    # File chứa user/mật khẩu của tài khoản qlbh_backup (chép từ mysql-sao-luu.cnf.example)
    [string]$FileCauHinh = 'C:\QLBH\sao-luu\mysql-sao-luu.cnf',
    [string]$CSDL = 'qlbh',
    # Nơi giữ bản sao lưu trong máy
    [string]$ThuMucLuu = 'C:\QLBH-SaoLuu',
    [int]$GiuSoNgay = 30,
    # Nơi giữ bản thứ hai NGOÀI máy. Để trống = không chép ra ngoài.
    [string]$ThuMucNgoai = '',
    [int]$GiuSoNgayNgoai = 90,
    # Chương trình age (tải age-...-windows-amd64.zip từ trang phát hành chính thức của age, giải nén vào đây)
    [string]$AgeExe = 'C:\QLBH\sao-luu\age\age.exe',
    # Khoá CÔNG KHAI age (dạng age1...). Khoá BÍ MẬT để giải mã KHÔNG để trên máy này.
    [string]$AgeKhoaCongKhai = ''
)

# Lỗi của lệnh PowerShell -> dừng ngay (nhảy vào khối catch bên dưới). Mã thoát của chương trình ngoài
# (mysqldump, age) không tự gây lỗi nên được kiểm tra riêng trong hàm Chay-ChuongTrinh.
$ErrorActionPreference = 'Stop'

# New-Item -Force: tạo thư mục nếu chưa có (có rồi thì thôi). | Out-Null: bỏ phần in ra màn hình.
New-Item -ItemType Directory -Force -Path $ThuMucLuu | Out-Null
$FileNhatKy = Join-Path $ThuMucLuu 'nhat-ky-sao-luu.txt'

# Hàm ghi 1 dòng nhật ký (có thời gian) ra màn hình và vào file nhật ký (UTF-8).
# Cú pháp '{0} {1}' -f a, b: chèn a vào {0}, b vào {1}; {0:yyyy-MM-dd HH:mm:ss} = định dạng ngày giờ.
function Ghi-NhatKy([string]$NoiDung) {
    $dong = '{0:yyyy-MM-dd HH:mm:ss} {1}' -f (Get-Date), $NoiDung
    Write-Host $dong
    Add-Content -Path $FileNhatKy -Value $dong -Encoding UTF8
}

# Hàm chạy 1 chương trình ngoài, chờ chạy xong; mã thoát khác 0 thì báo lỗi kèm nội dung lỗi chương trình in ra.
# Dùng System.Diagnostics.Process (.NET) thay vì "& chuong_trinh 2>&1" vì trên PowerShell 5.1 cách sau
# biến mọi dòng cảnh báo thành lỗi và đổi bảng mã đầu ra.
function Chay-ChuongTrinh([string]$Exe, [string]$ThamSo) {
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $Exe
    $psi.Arguments = $ThamSo
    $psi.UseShellExecute = $false          # chạy trực tiếp, cho phép lấy đầu ra
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    $p = [System.Diagnostics.Process]::Start($psi)
    # Đọc stdout bất đồng bộ + stderr đồng bộ để không bị "kẹt" khi chương trình in nhiều.
    $docRa = $p.StandardOutput.ReadToEndAsync()
    $loi = $p.StandardError.ReadToEnd()
    $p.WaitForExit()
    $null = $docRa.Result
    if ($p.ExitCode -ne 0) {
        throw ('{0} thoát với mã {1}: {2}' -f (Split-Path $Exe -Leaf), $p.ExitCode, $loi.Trim())
    }
}

$maThoat = 0
# Tên file theo thời điểm, ví dụ qlbh_2026-12-20_2130
$ten = 'qlbh_{0:yyyy-MM-dd_HHmm}' -f (Get-Date)
$fileSql = Join-Path $ThuMucLuu ($ten + '.sql')
$fileZip = Join-Path $ThuMucLuu ($ten + '.zip')

# try { ... } catch { ... } finally { ... }: chạy khối try; lỗi thì nhảy sang catch; finally LUÔN chạy (dọn file tạm).
try {
    Ghi-NhatKy "Bắt đầu sao lưu CSDL $CSDL"
    $mysqldump = Join-Path $MysqlBin 'mysqldump.exe'
    # Test-Path: kiểm tra file/thư mục có tồn tại không. -not: phủ định.
    if (-not (Test-Path $mysqldump)) { throw "Không thấy $mysqldump (sửa tham số -MysqlBin)" }
    if (-not (Test-Path $FileCauHinh)) { throw "Không thấy $FileCauHinh (chép từ mysql-sao-luu.cnf.example)" }

    # ---- Bước 1: dump. --defaults-extra-file PHẢI đứng đầu tiên trong danh sách tham số (quy định của MySQL).
    # Dấu `" trong chuỗi PowerShell = ký tự nháy kép thật (bao quanh đường dẫn có dấu cách).
    # --hex-blob (21/12/2026): ảnh sản phẩm (bảng product_image) ghi dạng hex 0x... -> file .sql toàn chữ, mở bằng
    # Notepad hay nạp lại bằng lệnh SOURCE đều không làm hỏng ảnh; nén .zip xong dung lượng gần như không đổi.
    $thamSo = "--defaults-extra-file=`"$FileCauHinh`" --single-transaction --no-tablespaces --hex-blob " +
              "--default-character-set=utf8mb4 --result-file=`"$fileSql`" $CSDL"
    Chay-ChuongTrinh $mysqldump $thamSo

    # ---- Bước 2: kiểm tra + nén. Get-Content -Tail 1: đọc dòng cuối của file.
    $dongCuoi = Get-Content -Path $fileSql -Tail 1
    if ($dongCuoi -notlike '-- Dump completed*') { throw "Bản dump không hoàn chỉnh (dòng cuối: $dongCuoi)" }
    Compress-Archive -Path $fileSql -DestinationPath $fileZip -CompressionLevel Optimal -Force
    Remove-Item $fileSql -Force
    # (Get-Item file).Length = dung lượng (byte); /1KB đổi ra KB; [math]::Round làm tròn.
    $kb = [math]::Round((Get-Item $fileZip).Length / 1KB, 1)
    Ghi-NhatKy "Đã tạo $fileZip ($kb KB)"

    # ---- Bước 3: xoá bản cũ trong máy. Where-Object { điều kiện }: lọc; $_ = phần tử đang xét.
    $hanXoa = (Get-Date).AddDays(-$GiuSoNgay)
    Get-ChildItem -Path $ThuMucLuu -Filter 'qlbh_*.zip' |
        Where-Object { $_.LastWriteTime -lt $hanXoa } |
        Remove-Item -Force

    # ---- Bước 4: bản ra ngoài máy (lỗi ở bước này không làm mất bản trong máy -> chỉ đặt mã thoát 2).
    if ($ThuMucNgoai -ne '') {
        try {
            New-Item -ItemType Directory -Force -Path $ThuMucNgoai | Out-Null
            if ($AgeKhoaCongKhai -ne '') {
                if (-not (Test-Path $AgeExe)) { throw "Không thấy $AgeExe" }
                $dich = Join-Path $ThuMucNgoai ($ten + '.zip.age')
                # Ghi ra tên tạm rồi mới đổi tên -> thư mục đồng bộ (Google Drive...) không tải lên file đang ghi dở.
                $tam = $dich + '.dang-ghi'
                Chay-ChuongTrinh $AgeExe ("-r $AgeKhoaCongKhai -o `"$tam`" `"$fileZip`"")
                Move-Item -Path $tam -Destination $dich -Force
            } else {
                $dich = Join-Path $ThuMucNgoai ($ten + '.zip')
                Copy-Item -Path $fileZip -Destination $dich -Force
                Ghi-NhatKy 'CẢNH BÁO: bản ra ngoài máy KHÔNG được mã hoá (chưa đặt -AgeKhoaCongKhai).'
            }
            Ghi-NhatKy "Đã chép ra ngoài: $dich"
            $hanXoaNgoai = (Get-Date).AddDays(-$GiuSoNgayNgoai)
            Get-ChildItem -Path $ThuMucNgoai -Filter 'qlbh_*' |
                Where-Object { $_.LastWriteTime -lt $hanXoaNgoai } |
                Remove-Item -Force
        } catch {
            # $_.Exception.Message = nội dung lỗi
            Ghi-NhatKy ("CẢNH BÁO: không chép được ra {0}: {1}" -f $ThuMucNgoai, $_.Exception.Message)
            $maThoat = 2
        }
    }
    Ghi-NhatKy 'XONG.'
} catch {
    Ghi-NhatKy ('LỖI: ' + $_.Exception.Message)
    $maThoat = 1
} finally {
    # Không để lại file .sql chưa nén/chưa mã hoá
    if (Test-Path $fileSql) { Remove-Item $fileSql -Force }
}
exit $maThoat
