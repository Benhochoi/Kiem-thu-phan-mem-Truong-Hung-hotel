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
& "$PSScriptRoot\integration\run-it.ps1" `
    -ProjectRoot $ProjectRoot `
    -Group $Group `
    -CaseId $CaseId `
    -Server $Server `
    -User $User `
    -Password $Password `
    -Screenshots:$Screenshots `
    -PromptPassword:$PromptPassword `
    -KeepDb:$KeepDb `
    -Assisted:$Assisted
exit $LASTEXITCODE
