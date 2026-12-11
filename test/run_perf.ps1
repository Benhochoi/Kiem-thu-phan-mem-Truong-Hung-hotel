<#
.SYNOPSIS
    Biên dịch và chạy Bộ Kiểm Thử Hiệu Năng Nâng Cấp (GUI Swing E2E trên EDT + Java Multi-threaded JDBC Harness)
    trên CSDL kiểm thử riêng Quanlykhachsan_test, tự sinh raw_samples_log.csv và tính lại kết quả bằng summarize.py.

.EXAMPLE
    # 1. Chạy thử lẻ 1 hoặc vài ca GUI thật (cửa sổ Swing tự mở, tự nhập, tự bấm nút và đo trên màn hình):
    powershell -ExecutionPolicy Bypass -File .\test\run_perf.ps1 -Cases PERF-01,PERF-02,PERF-03,PERF-04

    # 2. Chạy nhanh toàn bộ 20 ca (giữ đủ 100% số mẫu GUI 30/100, rút gọn cửa sổ giữ tải JDBC để kiểm tra nhanh):
    powershell -ExecutionPolicy Bypass -File .\test\run_perf.ps1 -Quick -ResetDb

    # 3. Chạy ĐẦY ĐỦ 100% thời lượng chuẩn báo cáo Word (bao gồm PERF-19 30 phút) trên snapshot DB mới:
    powershell -ExecutionPolicy Bypass -File .\test\run_perf.ps1 -ResetDb -Screenshots
#>
param(
    [string]$ProjectRoot = "",
    [string[]]$Cases = @(),
    [switch]$Quick,
    [switch]$ResetDb,
    [switch]$Screenshots,
    [switch]$AllowBrowser,
    [string]$DbHost = "",
    [string]$DbPort = "",
    [string]$TestDb = "",
    [string]$DbUser = "",
    [string]$DbPassword = "",
    [string]$AppUser = "",
    [string]$AppPassword = ""
)

$ErrorActionPreference = "Stop"
[Console]::InputEncoding  = [System.Text.Encoding]::UTF8
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding           = [System.Text.Encoding]::UTF8

$here = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($ProjectRoot)) {
    $ProjectRoot = (Resolve-Path (Join-Path $here "..")).Path
} else {
    $ProjectRoot = (Resolve-Path $ProjectRoot).Path
}

# Thiết lập thông số kết nối (ưu tiên: Tham số truyền vào -> Biến môi trường sẵn có -> Giá trị mặc định máy local)
if ($DbHost)      { $env:HOTEL_DB_HOST = $DbHost }      elseif (-not $env:HOTEL_DB_HOST)      { $env:HOTEL_DB_HOST = "localhost" }
if ($DbPort)      { $env:HOTEL_DB_PORT = $DbPort }      elseif (-not $env:HOTEL_DB_PORT)      { $env:HOTEL_DB_PORT = "1433" }
if ($TestDb)      { $env:HOTEL_TEST_DB = $TestDb }      elseif (-not $env:HOTEL_TEST_DB)      { $env:HOTEL_TEST_DB = "Quanlykhachsan_test" }
if ($DbUser)      { $env:HOTEL_DB_USER = $DbUser }      elseif (-not $env:HOTEL_DB_USER)      { $env:HOTEL_DB_USER = "sa" }
if ($DbPassword)  { $env:HOTEL_DB_PASSWORD = $DbPassword } elseif (-not $env:HOTEL_DB_PASSWORD) { $env:HOTEL_DB_PASSWORD = "11111111" }
if ($AppUser)     { $env:HOTEL_APP_USER = $AppUser }
if ($AppPassword) { $env:HOTEL_APP_PASSWORD = $AppPassword }

if ($env:HOTEL_TEST_DB -notmatch '^[a-zA-Z0-9_]+_test$') {
    throw "HOTEL_TEST_DB bắt buộc phải là CSDL thử nghiệm kết thúc bằng '_test' (hiện tại: $($env:HOTEL_TEST_DB))."
}

# Hỗ trợ cả truyền chuỗi "PERF-01,PERF-02" lẫn mảng PERF-01,PERF-02
$parsedCases = @()
foreach ($item in $Cases) {
    foreach ($part in ($item -split ',')) {
        $trimmed = $part.Trim().ToUpperInvariant()
        if ($trimmed -ne "") { $parsedCases += $trimmed }
    }
}

if ($parsedCases -contains 'PERF-14' -or $parsedCases -contains 'PERF-16') {
    throw "PERF-13 tự chạy nối tiếp tạo ra PERF-14; PERF-15 tự chạy nối tiếp tạo ra PERF-16. Hãy truyền PERF-13 hoặc PERF-15."
}
if ($parsedCases | Where-Object { $_ -notmatch '^PERF-(0[1-9]|1[0-9]|20)$' }) {
    throw "Mã ca kiểm thử không hợp lệ! Chỉ chấp nhận PERF-01 đến PERF-20."
}

# Kiểm tra CSDL kiểm thử đã tồn tại chưa; tự tạo hoặc reset nếu có cờ -ResetDb
$sqlServerAddr = "$($env:HOTEL_DB_HOST),$($env:HOTEL_DB_PORT)"
$dbExists = (& sqlcmd -S $sqlServerAddr -U $env:HOTEL_DB_USER -P $env:HOTEL_DB_PASSWORD -C -d master -h -1 -W -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM sys.databases WHERE name = '$($env:HOTEL_TEST_DB)';" | Out-String).Trim()
if ($ResetDb -or $dbExists -ne "1") {
    & (Join-Path $here "reset_test_db.ps1") -Server $sqlServerAddr -User $env:HOTEL_DB_USER -Password $env:HOTEL_DB_PASSWORD -TestDb $env:HOTEL_TEST_DB
}

$stamp = Get-Date -Format 'yyyyMMdd_HHmmss'
$runDir = Join-Path $here ("reports\Run_" + $stamp)
$buildDir = Join-Path $runDir "classes"
New-Item -ItemType Directory -Path $buildDir -Force | Out-Null

# Thu thập toàn bộ nguồn src\data\ (bao gồm cả src\data\GUI\*.java), thay riêng adapter kết nối test
$appSources = @(Get-ChildItem -Path (Join-Path $ProjectRoot "src\data") -Recurse -Filter "*.java" -File |
    Where-Object { $_.Name -ne "quanlynhanghi_khachsan.java" } |
    ForEach-Object { $_.FullName })
if (-not $appSources) {
    throw "Không tìm thấy mã nguồn tại $ProjectRoot\src\data"
}

$allSources = $appSources + @(
    (Join-Path $here "config\quanlynhanghi_khachsan.java"),
    (Join-Path $here "data\HotelPerf.java")
)

$sourcesArgFile = Join-Path $runDir "sources.txt"
$quotedLines = $allSources | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' }
[System.IO.File]::WriteAllLines($sourcesArgFile, $quotedLines, [System.Text.UTF8Encoding]::new($false))

Write-Host " -> Đang biên dịch mã nguồn ứng dụng (src/data + src/data/GUI) và HotelPerf..." -ForegroundColor Cyan
& javac -encoding UTF-8 -cp "$ProjectRoot\lib\*" -d $buildDir "@$sourcesArgFile"
if ($LASTEXITCODE -ne 0) {
    throw "Biên dịch thất bại! Kiểm tra thông báo lỗi javac ở trên."
}

# Copy tài nguyên ảnh giao diện để Swing nạp đầy đủ icon/logo như thực tế
foreach ($imgFolder in @((Join-Path $ProjectRoot "src\images"), (Join-Path $ProjectRoot "images"))) {
    if (Test-Path $imgFolder) {
        $destImg = Join-Path $buildDir "images"
        New-Item -ItemType Directory -Path $destImg -Force | Out-Null
        Copy-Item -Path "$imgFolder\*" -Destination $destImg -Recurse -Force
    }
}

$testHome = Join-Path $runDir "test-home"
New-Item -ItemType Directory -Path $testHome -Force | Out-Null

$noBrowserStr = (-not $AllowBrowser.IsPresent).ToString().ToLowerInvariant()
$quickStr     = $Quick.IsPresent.ToString().ToLowerInvariant()
$shotStr      = $Screenshots.IsPresent.ToString().ToLowerInvariant()

$jvmProps = @(
    "-Dfile.encoding=UTF-8",
    "-Dstdout.encoding=UTF-8",
    "-Dstderr.encoding=UTF-8",
    "--add-opens=java.desktop/java.awt=ALL-UNNAMED",
    "--add-opens=java.desktop/java.awt.peer=ALL-UNNAMED",
    "-Dhotel.out=$runDir",
    "-Duser.home=$testHome",
    "-Dhotel.quick=$quickStr",
    "-Dhotel.screenshots=$shotStr",
    "-Dhotel.nobrowser=$noBrowserStr"
)

Push-Location $ProjectRoot
try {
    & java @jvmProps -cp "$buildDir;$ProjectRoot\lib\*" data.HotelPerf @parsedCases
    $javaExit = $LASTEXITCODE
} finally {
    Pop-Location
    foreach ($tmpPath in @($buildDir, $sourcesArgFile, $testHome)) {
        if (Test-Path $tmpPath) {
            Remove-Item -Path $tmpPath -Recurse -Force -ErrorAction SilentlyContinue
        }
    }
}

if (Test-Path (Join-Path $runDir "raw_samples_log.csv")) {
    & python (Join-Path $here "summarize.py") $runDir
    if ($LASTEXITCODE -ne 0) {
        throw "Tổng hợp kết quả bằng summarize.py thất bại. Log thô vẫn được lưu tại: $runDir"
    }

    # Đồng bộ bản báo cáo mới nhất ra test\reports\latest để dễ mở nhanh
    $latestDir = Join-Path $here "reports\latest"
    New-Item -ItemType Directory -Path $latestDir -Force | Out-Null
    foreach ($fn in @("raw_samples_log.csv", "case_runs.csv", "phase_runs.csv", "phase_summary.csv", "fixture.txt", "ket_qua_hieu_nang_recomputed.csv", "ket_qua_hieu_nang_recomputed.md")) {
        $srcFile = Join-Path $runDir $fn
        if (Test-Path $srcFile) {
            Copy-Item -Path $srcFile -Destination (Join-Path $latestDir $fn) -Force
        }
    }
}

Write-Host "========================================================================" -ForegroundColor Green
Write-Host " Thư mục lưu bằng chứng lần chạy này : $runDir" -ForegroundColor Green
Write-Host " Bản mới nhất (MD / CSV / Raw Log)   : $(Join-Path $here 'reports\latest')" -ForegroundColor Green
Write-Host "========================================================================" -ForegroundColor Green

if ($javaExit -ne 0) {
    throw "HotelPerf kết thúc với mã lỗi $javaExit. Kiểm tra case_runs.csv tại $runDir"
}
