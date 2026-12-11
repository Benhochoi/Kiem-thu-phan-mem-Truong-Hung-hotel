<#
.SYNOPSIS
    Chạy tự động 100% toàn bộ 33 ca Kiểm thử tích hợp, theo từng nhóm Mục 3.1 / 3.2 / 3.3 / 3.4 để chụp minh chứng,
    hoặc chạy lẻ 1 / nhiều mã ca cụ thể qua tham số -CaseId.

.EXAMPLE
    # Chạy theo từng nhóm trong báo cáo Word để chụp ảnh terminal & giao diện:
    powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1 -Group DN
    powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1 -Group TP
    powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1 -Group HH
    powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1 -Group TT

    # Chạy toàn bộ 33 ca:
    powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1
#>
param(
    [string]$ProjectRoot = "",
    [string]$Group = "",
    [string[]]$CaseId = @(),
    [string]$Server = "",
    [string]$User = "",
    [string]$Password = "",
    [switch]$Screenshots,
    [switch]$PromptPassword,
    [switch]$KeepDb,
    [switch]$Assisted
)
$ErrorActionPreference = 'Stop'
[Console]::InputEncoding  = [System.Text.Encoding]::UTF8
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding           = [System.Text.Encoding]::UTF8

$integrationDir = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($ProjectRoot)) {
    $ProjectRoot = (Resolve-Path (Join-Path $integrationDir "..\..")).Path
} else {
    $ProjectRoot = (Resolve-Path $ProjectRoot).Path
}

& "$integrationDir\build.ps1" -ProjectRoot $ProjectRoot
if ($LASTEXITCODE -ne 0) { throw 'Build thất bại' }

if ($Server)   { $rawServer = $Server }   elseif ($env:HOTEL_DB_HOST) { $rawServer = "$($env:HOTEL_DB_HOST):1433" } else { $rawServer = "localhost:1433" }
if ($User)     { $dbUser = $User }        elseif ($env:HOTEL_DB_USER) { $dbUser = $env:HOTEL_DB_USER }              else { $dbUser = "sa" }

$jdbcServer = $rawServer -replace ',', ':'
$sqlcmdServer = $rawServer -replace ':', ','
$env:JUNIT_SERVER = $jdbcServer
$env:JUNIT_USER = $dbUser

if ($PromptPassword -or ($Assisted -and [string]::IsNullOrEmpty($Password))) {
    $sec = Read-Host 'Mật khẩu SQL Server (chỉ dùng trong tiến trình, không lưu file)' -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try {
        $env:JUNIT_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    }
} elseif ($Password) {
    $env:JUNIT_PASSWORD = $Password
} elseif ($env:HOTEL_DB_PASSWORD) {
    $env:JUNIT_PASSWORD = $env:HOTEL_DB_PASSWORD
} else {
    $env:JUNIT_PASSWORD = "11111111"
}

$groupBanner = ""
$groupCases = @()
if (-not [string]::IsNullOrWhiteSpace($Group)) {
    switch ($Group.Trim().ToUpperInvariant()) {
        { $_ -in @('DN', 'IT-DN', '3.1') } {
            $groupBanner = "3.1. Nhóm tích hợp đăng nhập, tài khoản và phân quyền (IT-DN-01 .. IT-DN-07)"
            $groupCases = 1..7 | ForEach-Object { "IT-DN-0$_" }
        }
        { $_ -in @('TP', 'IT-TP', '3.2') } {
            $groupBanner = "3.2. Nhóm tích hợp thuê phòng, khách hàng và trạng thái phòng (IT-TP-01 .. IT-TP-10)"
            $groupCases = 1..10 | ForEach-Object { ("IT-TP-{0:D2}" -f $_) }
        }
        { $_ -in @('HH', 'IT-HH', '3.3') } {
            $groupBanner = "3.3. Nhóm tích hợp sử dụng hàng hóa và tồn kho (IT-HH-01 .. IT-HH-07)"
            $groupCases = 1..7 | ForEach-Object { "IT-HH-0$_" }
        }
        { $_ -in @('TT', 'IT-TT', '3.4') } {
            $groupBanner = "3.4. Nhóm tích hợp thanh toán, trả phòng và thống kê doanh thu (IT-TT-01 .. IT-TT-09)"
            $groupCases = 1..9 | ForEach-Object { "IT-TT-0$_" }
        }
        default {
            throw "Tham số -Group không hợp lệ: '$Group'. Chỉ chấp nhận: DN (3.1), TP (3.2), HH (3.3), TT (3.4)."
        }
    }
}

$parsedCases = @() + $groupCases
foreach ($item in $CaseId) {
    foreach ($part in ($item -split ',')) {
        $trimmed = $part.Trim().ToUpperInvariant()
        if ($trimmed -ne "") {
            if ($trimmed -notmatch '^IT-(DN-0[1-7]|TP-(0[1-9]|10)|HH-0[1-7]|TT-0[1-9])$') {
                throw "Mã ca tích hợp không hợp lệ: $trimmed"
            }
            $parsedCases += $trimmed
        }
    }
}

$run = Get-Date -Format 'yyyyMMdd_HHmmss'
$classesDir = Join-Path $integrationDir "build\classes"
$junitJar = Join-Path $ProjectRoot "lib\junit-platform-console-standalone-1.11.4.jar"
$cp = "$classesDir;$ProjectRoot\lib\*;$junitJar"

if ($Assisted) {
    if ($parsedCases.Count -ne 1) {
        throw "Chế độ thủ công (-Assisted) yêu cầu truyền đúng 1 mã -CaseId (ví dụ: -CaseId IT-TP-02 -Assisted)."
    }
    $single = $parsedCases[0]
    $env:JUNIT_DB = 'Quanlykhachsan_JUnit_' + ($single -replace '-', '_') + '_' + $run + '_TEST'
    $report = Join-Path $integrationDir "reports\$single-$run"
    New-Item -ItemType Directory -Force $report | Out-Null
    $app = $null
    Push-Location $integrationDir
    try {
        & java "-Dfile.encoding=UTF-8" "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" -cp $cp support.SetupDatabase $single
        if ($LASTEXITCODE -ne 0) { throw 'Không tạo được DB kiểm thử. Không chạy test.' }
        [IO.File]::WriteAllText("$report\database.txt", $env:JUNIT_DB, [Text.UTF8Encoding]::new($false))
        $appArgs = @('-Dfile.encoding=UTF-8', '-Dstdout.encoding=UTF-8', '-Dstderr.encoding=UTF-8', '-cp', ('"' + $cp + '"'), 'data.App')
        $app = Start-Process -FilePath 'java' -ArgumentList $appArgs -WorkingDirectory $ProjectRoot -PassThru -RedirectStandardOutput "$report\app-stdout.txt" -RedirectStandardError "$report\app-stderr.txt"
        $method = $single -replace '-', '_'
        & java "-Dfile.encoding=UTF-8" "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" "-Dit.enabled=true" "-Dit.assisted=true" "-Dit.evidence=$report" -cp $cp org.junit.platform.console.ConsoleLauncher execute "--select-method=it.HotelIntegrationTest#$method" --fail-if-no-tests --details=tree "--reports-dir=$report"
        $result = $LASTEXITCODE
        Write-Host "Báo cáo: $report" -ForegroundColor Green
        Write-Host "DB giữ lại để đối chiếu: $env:JUNIT_DB" -ForegroundColor Green
    } finally {
        if ($app -and !$app.HasExited) { Stop-Process -Id $app.Id -ErrorAction SilentlyContinue }
        Remove-Item Env:JUNIT_PASSWORD -ErrorAction SilentlyContinue
        Pop-Location
    }
    exit $result
}

# ── CHẾ ĐỘ TỰ ĐỘNG 100% (MẶC ĐỊNH) ──
$tagSuffix = if ($Group) { "_" + ($Group.Trim().ToUpperInvariant() -replace '[^A-Z0-9]', '') } else { "" }
$env:JUNIT_DB = "Quanlykhachsan_JUnit_AUTO${tagSuffix}_${run}_TEST"
$report = Join-Path $integrationDir "reports\Auto${tagSuffix}_$run"
$testHome = Join-Path $report "test-home"
New-Item -ItemType Directory -Force $report, $testHome | Out-Null
[IO.File]::WriteAllText("$report\database.txt", $env:JUNIT_DB, [Text.UTF8Encoding]::new($false))

$selectors = @()
if ($parsedCases.Count -eq 0) {
    $selectors += "--select-class=it.HotelIntegrationTest"
    Write-Host "========================================================================" -ForegroundColor Yellow
    Write-Host " KIỂM THỬ TÍCH HỢP TỰ ĐỘNG (TOÀN BỘ 33 CA) | DB: $($env:JUNIT_DB)" -ForegroundColor Yellow
    Write-Host "========================================================================" -ForegroundColor Yellow
} else {
    foreach ($c in $parsedCases) {
        $m = $c -replace '-', '_'
        $selectors += "--select-method=it.HotelIntegrationTest#$m"
    }
    Write-Host "========================================================================" -ForegroundColor Yellow
    if ($groupBanner) {
        Write-Host " $groupBanner" -ForegroundColor Yellow
    } else {
        Write-Host " KIỂM THỬ TÍCH HỢP TỰ ĐỘNG ($($parsedCases.Count) CA: $($parsedCases -join ', '))" -ForegroundColor Yellow
    }
    Write-Host " CSDL kiểm thử: $($env:JUNIT_DB)" -ForegroundColor Yellow
    Write-Host "========================================================================" -ForegroundColor Yellow
}

$shotFlag = $Screenshots.IsPresent.ToString().ToLowerInvariant()

Push-Location $integrationDir
try {
    $jvmArgs = @(
        "-Dfile.encoding=UTF-8",
        "-Dstdout.encoding=UTF-8",
        "-Dstderr.encoding=UTF-8",
        "--add-opens=java.desktop/java.awt=ALL-UNNAMED",
        "--add-opens=java.desktop/java.awt.peer=ALL-UNNAMED",
        "-Duser.home=$testHome",
        "-Dhotel.nobrowser=true",
        "-Dit.screenshots=$shotFlag",
        "-Dit.enabled=true",
        "-Dit.evidence=$report",
        "-cp", $cp,
        "org.junit.platform.console.ConsoleLauncher",
        "execute"
    ) + $selectors + @(
        "--fail-if-no-tests",
        "--details=tree",
        "--reports-dir=$report"
    )

    & java @jvmArgs
    $result = $LASTEXITCODE

    if (Test-Path $testHome) {
        Remove-Item -Path $testHome -Recurse -Force -ErrorAction SilentlyContinue
    }

    # Đồng bộ báo cáo ra test\integration\reports\latest:
    # - Chạy đủ 33 ca: làm mới toàn bộ latest
    # - Chạy theo nhóm (-Group) hoặc ca lẻ (-CaseId): gộp/cập nhật vào latest để không mất minh chứng các nhóm khác
    $latestDir = Join-Path $integrationDir "reports\latest"
    if (($parsedCases.Count -eq 0) -and (Test-Path $latestDir)) {
        Remove-Item -Path $latestDir -Recurse -Force -ErrorAction SilentlyContinue
    }
    New-Item -ItemType Directory -Force $latestDir | Out-Null
    Copy-Item -Path "$report\*" -Destination $latestDir -Exclude "test-home" -Recurse -Force

    Write-Host "========================================================================" -ForegroundColor Green
    Write-Host " Báo cáo & bằng chứng từng ca : $report" -ForegroundColor Green
    if ($Screenshots) {
        Write-Host " Ảnh chụp giao diện tự động   : $(Join-Path $report 'screenshots')" -ForegroundColor Green
    }
    if ($KeepDb) {
        Write-Host " CSDL kiểm thử được giữ lại   : $($env:JUNIT_DB)" -ForegroundColor Green
    }
    Write-Host "========================================================================" -ForegroundColor Green
} finally {
    if (-not $KeepDb) {
        try {
            & sqlcmd -S $sqlcmdServer -U $dbUser -P $env:JUNIT_PASSWORD -C -d master -Q "IF DB_ID('$($env:JUNIT_DB)') IS NOT NULL BEGIN ALTER DATABASE [$($env:JUNIT_DB)] SET SINGLE_USER WITH ROLLBACK IMMEDIATE; DROP DATABASE [$($env:JUNIT_DB)]; END" | Out-Null
        } catch {
        }
    }
    Remove-Item Env:JUNIT_PASSWORD -ErrorAction SilentlyContinue
    Pop-Location
}
exit $result
