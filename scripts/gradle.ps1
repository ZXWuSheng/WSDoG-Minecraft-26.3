param([Parameter(ValueFromRemainingArguments = $true)][string[]]$GradleArgs)

$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskJavaExecutable = Get-ChildItem -Path (Join-Path $taskRoot '.tools\jdk25\*\bin\java.exe') -ErrorAction SilentlyContinue | Select-Object -First 1
$taskOldJavaHome = $env:JAVA_HOME
try {
    if ($taskJavaExecutable) {
        $env:JAVA_HOME = Split-Path (Split-Path $taskJavaExecutable.FullName -Parent) -Parent
    }
    Push-Location $taskRoot
    try {
        & (Join-Path $taskRoot 'gradlew.bat') @GradleArgs
        $taskExitCode = $LASTEXITCODE
    } finally { Pop-Location }
} finally { $env:JAVA_HOME = $taskOldJavaHome }
exit $taskExitCode
