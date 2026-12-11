param(
    [string]$ProjectRoot = ""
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
if (!(Test-Path "$ProjectRoot\src")) {
    throw 'ProjectRoot phải chứa thư mục src và lib của dự án gốc.'
}

$unitDir = Join-Path $ProjectRoot "test\unit"
$buildDir = Join-Path $integrationDir "build"
New-Item -ItemType Directory -Force "$buildDir\generated-src", "$buildDir\classes" | Out-Null
Get-ChildItem "$buildDir\classes" -Recurse -File -ErrorAction SilentlyContinue | Remove-Item -Force

$files = Get-ChildItem "$ProjectRoot\src" -Recurse -Filter *.java | Where-Object { $_.Name -notmatch '(Test|Tests)\.java$' }
$paths = @()
foreach ($f in $files) {
    if ($f.Name -ne 'quanlynhanghi_khachsan.java') {
        $paths += $f.FullName
    }
}

# Chỉ thay thành phần cấu hình JDBC trong bản build kiểm thử JUnit (ủy quyền sang TestDb có sẵn Connection Pool); không ghi đè src gốc.
$connection = @'
package data;
import java.sql.Connection;
public class quanlynhanghi_khachsan {
    public static Connection getConnection() {
        try {
            return support.TestDb.open();
        } catch (Exception e) {
            System.err.println("JUNIT test DB connection failed: " + e.getClass().getSimpleName());
            return null;
        }
    }
}
'@
[IO.File]::WriteAllText("$buildDir\generated-src\quanlynhanghi_khachsan.java", $connection, [Text.UTF8Encoding]::new($false))
$paths += "$buildDir\generated-src\quanlynhanghi_khachsan.java"
$paths += (Get-ChildItem "$integrationDir\support" -Filter *.java).FullName
$paths += (Get-ChildItem "$integrationDir\it" -Recurse -Filter *.java).FullName
if (Test-Path "$unitDir\data") {
    $paths += (Get-ChildItem "$unitDir\data" -Recurse -Filter *.java).FullName
}

$junit = Join-Path $ProjectRoot "lib\junit-platform-console-standalone-1.11.4.jar"
if (!(Test-Path $junit)) {
    throw "Thiếu JUnit jar tại $junit"
}

$argsFile = "$buildDir\sources.txt"
$lines = $paths | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' }
[IO.File]::WriteAllLines($argsFile, $lines, [Text.UTF8Encoding]::new($false))

& javac -encoding UTF-8 -cp "$ProjectRoot\lib\*;$junit" -d "$buildDir\classes" "@$argsFile"
if ($LASTEXITCODE -ne 0) {
    throw 'Biên dịch thất bại. Đọc lỗi javac ở trên.'
}

# Copy ảnh giao diện để ứng dụng Swing hiển thị đầy đủ logo/hình nền khi chạy kiểm thử tích hợp
foreach ($imgFolder in @((Join-Path $ProjectRoot "src\images"), (Join-Path $ProjectRoot "images"))) {
    if (Test-Path $imgFolder) {
        $destImg = Join-Path "$buildDir\classes" "images"
        New-Item -ItemType Directory -Path $destImg -Force | Out-Null
        Copy-Item -Path "$imgFolder\*" -Destination $destImg -Recurse -Force
    }
}

Write-Host 'Biên dịch JUnit (Unit + Integration) thành công. Src gốc giữ nguyên.' -ForegroundColor Cyan
