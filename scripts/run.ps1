param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$Arquivo,
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$Opcoes
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$jarPath = Join-Path $projectRoot 'dist\compilador-etapa3.jar'
if (-not (Test-Path $jarPath)) { & (Join-Path $PSScriptRoot 'build.ps1') }
& java -jar $jarPath $Arquivo @Opcoes
exit $LASTEXITCODE

