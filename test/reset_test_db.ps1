<#
.SYNOPSIS
    Tạo hoặc khôi phục lại CSDL kiểm thử độc lập Quanlykhachsan_test từ bản sao COPY_ONLY của Quanlykhachsan.
    Không sửa đổi, không xóa và không làm gián đoạn CSDL gốc Quanlykhachsan.
#>
param(
    [string]$Server = "localhost,1433",
    [string]$User = "sa",
    [string]$Password = "11111111",
    [string]$SourceDb = "Quanlykhachsan",
    [string]$TestDb = "Quanlykhachsan_test"
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

if ($TestDb -notmatch '^[A-Za-z0-9_]+_test$') {
    throw "Tên CSDL kiểm thử bắt buộc phải kết thúc bằng _test (hiện tại: $TestDb)"
}

# Truy vấn thư mục chứa file MDF thực tế của SQL Server để đặt file bản sao đúng chỗ
$queryPath = "SET NOCOUNT ON; SELECT TOP 1 physical_name FROM sys.master_files WHERE database_id = DB_ID('$SourceDb') AND type = 0;"
$mdfOrig = (& sqlcmd -S $Server -U $User -P $Password -C -d master -h -1 -W -Q $queryPath | Out-String).Trim()
if (-not $mdfOrig) {
    throw "Không tìm thấy CSDL nguồn '$SourceDb' trên máy chủ '$Server'."
}

$dataDir = Split-Path -Parent $mdfOrig
$bakFile = Join-Path $dataDir "${TestDb}_snapshot.bak"
$testMdf = Join-Path $dataDir "${TestDb}.mdf"
$testLdf = Join-Path $dataDir "${TestDb}_log.ldf"

$sql = @"
BACKUP DATABASE [$SourceDb] TO DISK = N'$bakFile' WITH COPY_ONLY, INIT, SKIP;
IF DB_ID('$TestDb') IS NOT NULL BEGIN
    ALTER DATABASE [$TestDb] SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
END
RESTORE DATABASE [$TestDb] FROM DISK = N'$bakFile'
WITH MOVE N'$SourceDb' TO N'$testMdf',
     MOVE N'${SourceDb}_log' TO N'$testLdf',
     REPLACE, RECOVERY;
ALTER DATABASE [$TestDb] SET MULTI_USER;
"@

Write-Host " -> Đang tạo/khôi phục snapshot sạch cho CSDL kiểm thử [$TestDb] từ [$SourceDb]..." -ForegroundColor Cyan
& sqlcmd -S $Server -U $User -P $Password -C -d master -Q $sql | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "Khôi phục CSDL kiểm thử $TestDb thất bại!"
}
Write-Host " -> CSDL kiểm thử [$TestDb] đã sẵn sàng (ONLINE)!" -ForegroundColor Green
