param(
    [string]$ProjectRoot = ""
)
$ErrorActionPreference = 'Stop'
$unitDir = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($ProjectRoot)) {
    $ProjectRoot = (Resolve-Path (Join-Path $unitDir "..\..")).Path
} else {
    $ProjectRoot = (Resolve-Path $ProjectRoot).Path
}

$integrationDir = Join-Path $ProjectRoot "test\integration"
& "$integrationDir\build.ps1" -ProjectRoot $ProjectRoot
if (!$?) { throw 'Build thất bại' }

$reportDir = Join-Path $unitDir "reports"
New-Item -ItemType Directory -Force $reportDir | Out-Null

$classesDir = Join-Path $integrationDir "build\classes"
$junitJar = Join-Path $ProjectRoot "lib\junit-platform-console-standalone-1.11.4.jar"
$cp = "$classesDir;$ProjectRoot\lib\*;$junitJar"

& java "-Dfile.encoding=UTF-8" -cp $cp org.junit.platform.console.ConsoleLauncher execute `
    "--scan-class-path=$classesDir" `
    --include-tag=unit `
    --fail-if-no-tests `
    --details=tree `
    "--reports-dir=$reportDir"
exit $LASTEXITCODE
