param(
    [string]$ProjectRoot = ""
)
& "$PSScriptRoot\unit\run-unit.ps1" -ProjectRoot $ProjectRoot
exit $LASTEXITCODE
