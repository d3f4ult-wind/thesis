<#
=====================================================================================
tai-sao-luu-ve-pc.ps1 – TẢI các bản sao lưu từ máy chủ cloud VỀ MÁY TÍNH Ở QUÁN (CÁCH 2, quyết định D03)

Chạy trên máy Windows ở quán (không phải trên máy chủ). Task Scheduler gọi mỗi ngày.
Script dùng sftp.exe có sẵn trong Windows 10/11 (OpenSSH Client), đăng nhập bằng tài khoản "saoluu" trên máy chủ –
tài khoản này CHỈ ĐỌC được thư mục sao lưu (không có shell, không sửa/xoá được gì; cấu hình ở HUONG_DAN_CLOUD.md).
File sao lưu đã được mã hoá bằng age trên máy chủ -> đường truyền và nơi lưu đều chỉ thấy dữ liệu đã mã hoá.

Script làm:
  1) sftp tải mọi file qlbh_* trong /sao-luu của máy chủ về $ThuMucDich (file đã có thì tải đè, giữ nguyên giờ gốc)
  2) Cảnh báo nếu bản mới nhất cũ hơn $CanhBaoSauGio giờ (nghĩa là sao lưu trên máy chủ đã ngừng chạy!)
  3) Xoá bản cũ hơn $GiuSoNgay ngày trong $ThuMucDich
  Nhật ký: $ThuMucDich\nhat-ky-tai-sao-luu.txt   Mã thoát: 0 = ổn; 1 = lỗi tải; 2 = tải được nhưng bản mới nhất đã cũ.

Chạy tay:  powershell -NoProfile -ExecutionPolicy Bypass -File C:\QLBH-SaoLuu-Cloud\tai-sao-luu-ve-pc.ps1
Lần ĐẦU phải chạy tay 1 lệnh sftp để chấp nhận "dấu vân tay" máy chủ (xem hướng dẫn) – script chạy chế độ
BatchMode, gặp máy chủ lạ sẽ từ chối (chống giả mạo máy chủ).
File lưu UTF-8 CÓ BOM để Windows PowerShell 5.1 đọc đúng tiếng Việt.
=====================================================================================
#>
param(
    # Tên miền (hoặc IP) máy chủ – giống DOMAIN trong .env
    [string]$MayChu = 'ten-cua-hang.duckdns.org',
    [string]$TaiKhoan = 'saoluu',
    # Khoá SSH riêng của máy quán (tạo bằng ssh-keygen, xem hướng dẫn). Join-Path nối đường dẫn đúng kiểu Windows.
    [string]$KhoaSsh = (Join-Path $env:USERPROFILE '.ssh\qlbh_saoluu'),
    [string]$ThuMucDich = 'C:\QLBH-SaoLuu-Cloud',
    [int]$GiuSoNgay = 90,
    [int]$CanhBaoSauGio = 36
)

$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $ThuMucDich | Out-Null
$FileNhatKy = Join-Path $ThuMucDich 'nhat-ky-tai-sao-luu.txt'

function Ghi-NhatKy([string]$NoiDung) {
    $dong = '{0:yyyy-MM-dd HH:mm:ss} {1}' -f (Get-Date), $NoiDung
    Write-Host $dong
    Add-Content -Path $FileNhatKy -Value $dong -Encoding UTF8
}

$maThoat = 0
# File lệnh cho sftp (chế độ batch). Không dùng "lcd" (đường dẫn Windows có dấu \ dễ bị sftp hiểu nhầm):
# thay vào đó chạy sftp với THƯ MỤC LÀM VIỆC = $ThuMucDich nên "get" tải thẳng vào đó.
$fileLenh = Join-Path $env:TEMP 'qlbh-sftp-lenh.txt'
try {
    # Đường dẫn sftp.exe của Windows (OpenSSH Client là tính năng có sẵn của Windows 10 1809+ và Windows 11).
    $sftp = Join-Path $env:SystemRoot 'System32\OpenSSH\sftp.exe'
    if (-not (Test-Path $sftp)) { throw "Không thấy $sftp – bật OpenSSH Client trong Settings > System > Optional features" }
    if (-not (Test-Path $KhoaSsh)) { throw "Không thấy khoá SSH $KhoaSsh" }

    # cd /sao-luu: thư mục sao lưu trên máy chủ (tài khoản saoluu bị "nhốt" trong /srv/qlbh-sftp nên thấy nó là /sao-luu).
    # get -p qlbh_*: tải mọi file bắt đầu bằng qlbh_, -p giữ nguyên ngày giờ gốc của file.
    # Ghi file lệnh dạng UTF-8 KHÔNG BOM, xuống dòng kiểu Linux (`n) – sftp đọc chuẩn nhất với định dạng này.
    # `n trong chuỗi nháy kép của PowerShell = ký tự xuống dòng.
    [System.IO.File]::WriteAllText($fileLenh, "cd /sao-luu`nget -p qlbh_*`n", (New-Object System.Text.UTF8Encoding($false)))

    # Chạy sftp bằng System.Diagnostics.Process để lấy được mã thoát + thông báo lỗi (an toàn trên PowerShell 5.1).
    #   -o BatchMode=yes     : không bao giờ hỏi mật khẩu/xác nhận (chạy tự động) – thiếu khoá hoặc máy chủ lạ thì báo lỗi
    #   -o ConnectTimeout=30 : quá 30 giây không kết nối được thì bỏ
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $sftp
    $psi.Arguments = ('-b "{0}" -i "{1}" -o BatchMode=yes -o ConnectTimeout=30 {2}@{3}' -f $fileLenh, $KhoaSsh, $TaiKhoan, $MayChu)
    $psi.WorkingDirectory = $ThuMucDich
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    Ghi-NhatKy "Tải sao lưu từ $TaiKhoan@$MayChu ..."
    $p = [System.Diagnostics.Process]::Start($psi)
    $docRa = $p.StandardOutput.ReadToEndAsync()
    $loi = $p.StandardError.ReadToEnd()
    $p.WaitForExit()
    $null = $docRa.Result
    if ($p.ExitCode -ne 0) { throw ('sftp thoát với mã {0}: {1}' -f $p.ExitCode, $loi.Trim()) }

    # Kiểm tra độ "tươi" của bản mới nhất. Sort-Object ... -Descending: sắp xếp giảm dần; Select-Object -First 1: lấy phần tử đầu.
    $moiNhat = Get-ChildItem -Path $ThuMucDich -Filter 'qlbh_*' |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($null -eq $moiNhat) {
        Ghi-NhatKy 'CẢNH BÁO: không có file sao lưu nào trên máy chủ!'
        $maThoat = 2
    } else {
        $soGio = [math]::Round(((Get-Date) - $moiNhat.LastWriteTime).TotalHours, 1)
        if ($soGio -gt $CanhBaoSauGio) {
            Ghi-NhatKy ("CẢNH BÁO: bản mới nhất {0} đã cũ {1} giờ – kiểm tra cron sao lưu trên máy chủ!" -f $moiNhat.Name, $soGio)
            $maThoat = 2
        } else {
            Ghi-NhatKy ("OK: bản mới nhất {0} ({1} giờ trước)." -f $moiNhat.Name, $soGio)
        }
    }

    # Xoá bản quá cũ trên máy quán
    $hanXoa = (Get-Date).AddDays(-$GiuSoNgay)
    Get-ChildItem -Path $ThuMucDich -Filter 'qlbh_*' |
        Where-Object { $_.LastWriteTime -lt $hanXoa } |
        Remove-Item -Force
} catch {
    Ghi-NhatKy ('LỖI: ' + $_.Exception.Message)
    $maThoat = 1
} finally {
    if (Test-Path $fileLenh) { Remove-Item $fileLenh -Force }
}
exit $maThoat
